package com.yourplatform.core.jobgateway;

import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.infrastructure.redis.RateLimitService;
import com.yourplatform.core.infrastructure.redis.WorkerRegistryService;
import com.yourplatform.core.infrastructure.security.ApiKeyPrincipalResolver;
import com.yourplatform.core.infrastructure.security.CurrentServicePrincipal;
import com.yourplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.yourplatform.core.infrastructure.zeebe.dto.ActivatedJobResult;
import com.yourplatform.core.integration.ServiceEntity;
import com.yourplatform.core.integration.ServiceRepository;
import com.yourplatform.core.integration.ServiceTopicPermissionRepository;
import com.yourplatform.core.job.JobEntity;
import com.yourplatform.core.job.JobRepository;
import com.yourplatform.core.jobgateway.dto.*;
import com.yourplatform.core.processinstance.ProcessInstanceRepository;
import com.yourplatform.core.topic.TopicConfigEntity;
import com.yourplatform.core.topic.TopicConfigRepository;
import com.yourplatform.core.topic.TopicEntity;
import com.yourplatform.core.topic.TopicRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
* Implements UC-59 -> UC-64, the server side of the Client SDK. Every Zeebe
* interaction goes through { @link ZeebeCommandService }; worker liveness is
* tracked via { @link WorkerRegistryService } (Redis, TTL 60s).
*/
@Service
@RequiredArgsConstructor
public class JobGatewayServiceImpl implements JobGatewayService {

    private static final int DEFAULT_MAX_JOBS = 10;
    private static final long DEFAULT_JOB_TIMEOUT_MS = 300_000L;
    private static final long DEFAULT_LONG_POLL_MS = 30_000L;
    private static final double DEADLINE_EXTENSION_THRESHOLD = 0.20;

    private final ApiKeyPrincipalResolver apiKeyPrincipalResolver;
    private final ServiceRepository serviceRepository;
    private final ServiceTopicPermissionRepository serviceTopicPermissionRepository;
    private final TopicRepository topicRepository;
    private final TopicConfigRepository topicConfigRepository;
    private final JobRepository jobRepository;
    private final ProcessInstanceRepository processInstanceRepository;

    private final ZeebeCommandService zeebeCommandService;
    private final WorkerRegistryService workerRegistryService;
    private final RateLimitService rateLimitService;

    @Override
    public RegisterWorkerResponse registerWorker(String apiKey, String environment, RegisterWorkerRequest request) {
        // Step 1: authenticate the calling service
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);

        // Step 2: check topic permissions, splitting requested topics into granted/rejected
        List<UUID> grantedTopicIds = serviceTopicPermissionRepository.findActiveTopicIdsByServiceId(principal.getId());
        Map<String, UUID> topicNameToId = topicRepository.findByEnvironmentIdAndNameIn(principal.getEnvironmentId(), request.getTopicNames())
        .stream().collect(Collectors.toMap(TopicEntity::getName, TopicEntity::getId));

        List<String> granted = new ArrayList<>();
        List<Map<String, String>> rejected = new ArrayList<>();
        for (String topicName : request.getTopicNames()) {
            UUID topicId = topicNameToId.get(topicName);
            if (topicId != null && grantedTopicIds.contains(topicId)) {
                granted.add(topicName);
            }
            else {
                rejected.add(Map.of("topicName", topicName, "reason", "Service is not permitted to access this topic"));
            }
        }

        // Step 3: register the worker in Redis with a 60s TTL
        WorkerRegistryEntry entry = new WorkerRegistryEntry(request.getWorkerId(), principal.getId(), granted,
            request.getMaxJobs() == null ? DEFAULT_MAX_JOBS : request.getMaxJobs(),
            request.getJobTimeoutMs() == null ? DEFAULT_JOB_TIMEOUT_MS : request.getJobTimeoutMs(), Instant.now());
        workerRegistryService.register(entry);

        // Step 4: refresh the service heartbeat since registration implies liveness
        updateHeartbeat(principal.getId());

        RegisterWorkerResponse response = new RegisterWorkerResponse();
        response.setWorkerId(request.getWorkerId());
        response.setServiceId(principal.getId());
        response.setServiceName(principal.getServiceName());
        response.setGrantedTopics(granted);
        response.setRejectedTopics(rejected);
        response.setRegisteredAt(OffsetDateTime.now());
        return response;
    }

    @Override
    public FetchJobsResponse fetchJobs(String apiKey, String environment, String workerId, List<String> topicNames,
        Integer maxJobs, Long jobTimeoutMs, Long longPollMs) {
        // Step 1: authenticate and validate the worker is currently registered
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);
        WorkerRegistryEntry worker = workerRegistryService.get(workerId)
        .orElseThrow(() - > BusinessException.of(ErrorCode.WORKER_NOT_REGISTERED, "Worker not registered or TTL expired"));

        // Step 2: restrict the requested topics to the worker's granted set
        List<String> validTopics = topicNames.stream().filter(worker.getGrantedTopics()::contains).collect(Collectors.toList());

        // Step 3: enforce concurrency/throughput rate limits for the owning service
        ServiceEntity service = serviceRepository.findById(principal.getId()).orElseThrow();
        boolean allowed = rateLimitService.tryAcquire("service:" + service.getId(),
                service.getMaxTasksPerSecond() == null ? 1000 : service.getMaxTasksPerSecond().doubleValue(), 10);
        if (!allowed) {
            return new FetchJobsResponse(List.of(), 0);
        }

        // Step 4: fan-out ActivateJobsCommand once per topic (Zeebe has no multi-type fetch)
        int effectiveMaxJobs = maxJobs == null ? worker.getMaxJobs() : Math.min(maxJobs, 100);
        long timeoutMs = jobTimeoutMs == null ? worker.getJobTimeoutMs() : jobTimeoutMs;
        Duration timeout = Duration.ofMillis(timeoutMs);

        List<ActivatedJobResult> allActivated = new ArrayList<>();
        for (String topicName : validTopics) {
            List<ActivatedJobResult> activated = zeebeCommandService.activateJobs(topicName, effectiveMaxJobs, workerId, timeout);
            allActivated.addAll(activated);
            if (allActivated.size() >= effectiveMaxJobs) break;
        }
        List<ActivatedJobResult> truncated = allActivated.stream().limit(effectiveMaxJobs).collect(Collectors.toList());

        // Step 5: upsert the "jobs" shadow table for every activated job
        List<ActivatedJobDto> dtoList = new ArrayList<>();
        for (ActivatedJobResult activated : truncated) {
            upsertLockedJob(activated, principal.getId(), workerId, service.getEnvironmentId());
            dtoList.add(new ActivatedJobDto(activated.jobKey(), activated.type(),
                    processInstanceRepository.findByZeebeProcessInstanceKey(activated.processInstanceKey())
                            .map(pi -> pi.getId()).orElse(null),
                    activated.bpmnProcessId(), activated.elementId(), activated.elementName(),
                    activated.variables(), OffsetDateTime.ofInstant(activated.deadline(), java.time.ZoneOffset.UTC), activated.retries()));
        }

        // Step 6: increment concurrency counters used by rate limiting
        dtoList.forEach(j -> rateLimitService.incrementConcurrency("service:" + service.getId()));

        return new FetchJobsResponse(dtoList, dtoList.size());
    }

    @Override
    @Transactional
    public CompleteJobResponse completeJob(String apiKey, String environment, Long jobKey, CompleteJobRequest request) {
        // Step 1: authenticate
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);

        // Step 2: dispatch CompleteJobCommand with JSON-plain output variables
        zeebeCommandService.completeJob(jobKey, request.getVariables());

        // Step 3: update the shadow record
        JobEntity job = jobRepository.findByZeebeJobKey(jobKey)
                .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Job not found"));
        job.setStatus("completed");
        job.setCompletedAt(OffsetDateTime.now());
        job.setProcessingDurationMs((int) java.time.Duration.between(job.getCreatedAt(), OffsetDateTime.now()).toMillis());
        jobRepository.save(job);
        rateLimitService.decrementConcurrency("service:" + principal.getId());

        return new CompleteJobResponse(jobKey, "completed", job.getCompletedAt());
    }

    @Override
    @Transactional
    public FailJobResponse failJob(String apiKey, String environment, Long jobKey, FailJobRequest request) {
        // Step 1: authenticate and load the job + its topic configuration
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);
        JobEntity job = jobRepository.findByZeebeJobKey(jobKey)
                .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Job not found"));
        TopicConfigEntity topicConfig = topicConfigRepository.findByTopicId(job.getTopicId()).orElse(null);

        // Step 2: compute the remaining retry count
        int currentRemaining = job.getRetryRemaining() != null ? job.getRetryRemaining()
                : (topicConfig != null ? topicConfig.getRetryMaxCount() : 0);
        int retriesRemaining = Math.max(0, currentRemaining - 1);

        // Step 3: compute the native retry backoff duration
        Long backoffMs = request.getRetryBackoffMs();
        if (backoffMs == null && topicConfig != null) {
            backoffMs = computeBackoff(topicConfig, job.getRetryCount() + 1);
        }
        Duration backoff = backoffMs == null ? null : Duration.ofMillis(backoffMs);

        // Step 4: dispatch FailJobCommand
        zeebeCommandService.failJob(jobKey, retriesRemaining, backoff, request.getErrorMessage());

        // Step 5: update the shadow record
        job.setStatus(retriesRemaining > 0 ? "pending" : "failed");
        job.setRetryCount(job.getRetryCount() + 1);
        job.setRetryRemaining(retriesRemaining);
        job.setErrorMessage(request.getErrorMessage());
        job.setErrorDetails(request.getErrorDetails());
        jobRepository.save(job);
        rateLimitService.decrementConcurrency("service:" + principal.getId());

        // Step 6: when retries are exhausted, Zeebe raises an incident — pre-seed a shadow row,
        // the Sync Consumer will enrich it fully once the INCIDENT_CREATED record arrives
        UUID incidentId = null;
        boolean incidentCreated = retriesRemaining == 0;
        if (incidentCreated) {
            var incident = new com.yourplatform.core.incident.IncidentEntity();
            incident.setProcessInstanceId(job.getProcessInstanceId());
            incident.setJobId(job.getId());
            incident.setTopicId(job.getTopicId());
            incident.setIncidentType("JOB_NO_RETRIES");
            incident.setIncidentMessage(request.getErrorMessage());
            incident.setStatus("open");
            incident.setRetryAttempts(0);
            incidentId = jobRepository.preSeedIncidentForFailedJob(incident).getId();
        }

        return new FailJobResponse(jobKey, job.getStatus(), retriesRemaining, incidentCreated, incidentId);
    }

    @Override
    @Transactional
    public ThrowBpmnErrorResponse throwBpmnError(String apiKey, String environment, Long jobKey, ThrowBpmnErrorRequest request) {
        // Step 1: authenticate
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);

        // Step 2: dispatch ThrowErrorCommand — Zeebe rejects unknown error codes against the BPMN's closed set
        zeebeCommandService.throwBpmnError(jobKey, request.getErrorCode(), request.getErrorMessage(), request.getVariables());

        // Step 3: update the shadow record
        JobEntity job = jobRepository.findByZeebeJobKey(jobKey)
        .orElseThrow(() - > BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Job not found"));
        job.setStatus("bpmn_error_thrown");
        job.setErrorCode(request.getErrorCode());
        job.setCompletedAt(OffsetDateTime.now());
        jobRepository.save(job);
        rateLimitService.decrementConcurrency("service:" + principal.getId());

        return new ThrowBpmnErrorResponse(jobKey, "bpmn_error_thrown", request.getErrorCode(), job.getCompletedAt());
    }

    @Override
    @Transactional
    public HeartbeatResponse heartbeat(String apiKey, String environment, HeartbeatRequest request) {
        // Step 1: authenticate
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);

        // Step 2: refresh worker TTL
        boolean workerFound = workerRegistryService.refreshTtl(request.getWorkerId());

        // Step 3: update the service heartbeat timestamp / connection status
        updateHeartbeat(principal.getId());

        // Step 4: extend deadlines for active jobs nearing expiry
        int extendedCount = 0;
        if (request.getActiveJobKeys() != null) {
            for (Long jobKey : request.getActiveJobKeys()) {
                Optional<JobEntity> jobOpt = jobRepository.findByZeebeJobKey(jobKey);
                if (jobOpt.isEmpty() || jobOpt.get().getLockExpiryTime() == null) continue;
                JobEntity job = jobOpt.get();
                long totalMs = Duration.between(job.getCreatedAt(), job.getLockExpiryTime()).toMillis();
                long remainingMs = Duration.between(OffsetDateTime.now(), job.getLockExpiryTime()).toMillis();
                if (totalMs > 0 && (double) remainingMs / totalMs < DEADLINE_EXTENSION_THRESHOLD) {
                    TopicConfigEntity config = topicConfigRepository.findByTopicId(job.getTopicId()).orElse(null);
                    long lockMs = config != null ? config.getLockTimeoutMs() : DEFAULT_JOB_TIMEOUT_MS;
                    zeebeCommandService.updateJobTimeout(jobKey, Duration.ofMillis(lockMs));
                    job.setLockExpiryTime(OffsetDateTime.now().plus(Duration.ofMillis(lockMs)));
                    jobRepository.save(job);
                    extendedCount++;
                }
            }
        }

        HeartbeatResponse response = new HeartbeatResponse();
        response.setAcknowledged(true);
        response.setExtendedDeadlinesCount(extendedCount);
        response.setServerTimestamp(OffsetDateTime.now());
        return response;
    }

    // ---------------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------------

    private void updateHeartbeat(UUID serviceId) {
        serviceRepository.findById(serviceId).ifPresent(service -> {
                service.setLastHeartbeatAt(OffsetDateTime.now());
                service.setConnectionStatus("online");
                serviceRepository.save(service);
            });
    }

    private void upsertLockedJob(ActivatedJobResult activated, UUID serviceId, String workerId, UUID environmentId) {
        JobEntity job = jobRepository.findByZeebeJobKey(activated.jobKey()).orElseGet(JobEntity::new);
        job.setZeebeJobKey(activated.jobKey());
        job.setElementInstanceKey(activated.elementInstanceKey());
        job.setProcessInstanceId(processInstanceRepository.findByZeebeProcessInstanceKey(activated.processInstanceKey())
            .map(pi -> pi.getId()).orElse(null));
        job.setTopicId(topicRepository.findByEnvironmentIdAndName(environmentId, activated.type()).map(TopicEntity::getId).orElse(null));
        job.setActivityId(activated.elementId());
        job.setActivityName(activated.elementName());
        job.setStatus("locked");
        job.setLockedByServiceId(serviceId);
        job.setLockExpiryTime(OffsetDateTime.ofInstant(activated.deadline(), java.time.ZoneOffset.UTC));
        job.setWorkerInstanceId(workerId);
        job.setRetryRemaining(activated.retries());
        jobRepository.save(job);
    }

    private long computeBackoff(TopicConfigEntity config, int attempt) {
        if ("fixed".equals(config.getRetryBackoffStrategy())) {
            return config.getRetryInitialIntervalMs();
        }
        double multiplier = config.getRetryBackoffMultiplier() == null ? 2.0 : config.getRetryBackoffMultiplier().doubleValue();
        long interval = (long) (config.getRetryInitialIntervalMs() * Math.pow(multiplier, attempt));
        return config.getRetryMaxIntervalMs() != null ? Math.min(interval, config.getRetryMaxIntervalMs()) : interval;
    }
}
