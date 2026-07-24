package com.workflowplatform.core.jobgateway;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.infrastructure.redis.ratelimit.RateLimitService;
import com.workflowplatform.core.infrastructure.redis.workerregistry.WorkerRegistryService;
import com.workflowplatform.core.infrastructure.security.ApiKeyPrincipalResolver;
import com.workflowplatform.core.infrastructure.security.CurrentServicePrincipal;
import com.workflowplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.workflowplatform.core.infrastructure.zeebe.dto.ActivatedJobResult;
import com.workflowplatform.core.integration.ServiceEntity;
import com.workflowplatform.core.integration.ServiceRepository;
import com.workflowplatform.core.integration.ServiceTopicPermissionRepository;
import com.workflowplatform.core.job.JobEntity;
import com.workflowplatform.core.job.JobRepository;
import com.workflowplatform.core.jobgateway.dto.*;
import com.workflowplatform.core.processinstance.ProcessInstanceRepository;
import com.workflowplatform.core.topic.TopicConfigEntity;
import com.workflowplatform.core.topic.TopicConfigRepository;
import com.workflowplatform.core.topic.TopicEntity;
import com.workflowplatform.core.topic.TopicRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service implementation for managing the Client SDK Job Gateway.
 */
@Service
@RequiredArgsConstructor
public class JobGatewayServiceImpl implements JobGatewayService {

    private static final int DEFAULT_MAX_JOBS = 10;
    private static final long DEFAULT_JOB_TIMEOUT_MS = 300_000L;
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
        // Step 1: Authenticate the calling service using API Key resolver
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);

        // Step 2: Query active permitted topic IDs for this service
        List<UUID> grantedTopicIds = serviceTopicPermissionRepository.findActiveTopicIdsByServiceId(principal.getId());
        Map<String, UUID> topicNameToId = topicRepository
                .findByEnvironmentIdAndNameIn(principal.getEnvironmentId(), request.getTopicNames())
                .stream().collect(Collectors.toMap(TopicEntity::getName, TopicEntity::getId));

        // Step 3: Split requested topics into granted list and typed RejectedTopic
        // objects
        List<String> granted = new ArrayList<>();
        List<RegisterWorkerResponse.RejectedTopic> rejectedTopics = new ArrayList<>();
        for (String topicName : request.getTopicNames()) {
            UUID topicId = topicNameToId.get(topicName);
            if (topicId != null && grantedTopicIds.contains(topicId)) {
                granted.add(topicName);
            } else {
                rejectedTopics.add(RegisterWorkerResponse.RejectedTopic.builder()
                        .topicName(topicName)
                        .reason("Service is not permitted to access this topic")
                        .build());
            }
        }

        // Step 4: Build registry entry — now includes serviceName + metadata (Vòng 8
        // Lượt 1)
        Instant now = Instant.now();
        WorkerRegistryEntry entry = new WorkerRegistryEntry(
                request.getWorkerId(),
                principal.getId(),
                principal.getServiceName(),
                granted,
                request.getMaxJobs() == null ? DEFAULT_MAX_JOBS : request.getMaxJobs(),
                request.getJobTimeoutMs() == null ? DEFAULT_JOB_TIMEOUT_MS : request.getJobTimeoutMs(),
                now,
                request.getMetadata() // may be null for older SDKs
        );
        workerRegistryService.register(entry);

        // Step 5: Refresh the service heartbeat and state on successful registration
        updateHeartbeat(principal.getId());

        // Step 6: Construct and return the worker registration response payload
        return RegisterWorkerResponse.builder()
                .workerId(request.getWorkerId())
                .serviceId(principal.getId())
                .serviceName(principal.getServiceName())
                .grantedTopics(granted)
                .rejectedTopics(rejectedTopics)
                .registeredAt(now)
                .build();
    }

    @Override
    public FetchJobsResponse fetchJobs(String apiKey, String environment, String workerId, List<String> topicNames,
            Integer maxJobs, Long jobTimeoutMs, Long longPollMs) {
        // Step 1: Authenticate the service and verify that the worker registration is
        // still active
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);
        WorkerRegistryEntry worker = workerRegistryService.get(workerId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.WORKER_NOT_REGISTERED,
                        "Worker not registered or TTL expired"));

        // Step 2: Restrict the incoming topics list to the worker's granted topics
        List<String> validTopics = topicNames.stream().filter(worker.getGrantedTopics()::contains)
                .collect(Collectors.toList());

        // Step 3: Enforce throughput rate limiting for the calling service
        ServiceEntity service = serviceRepository.findById(principal.getId()).orElseThrow();
        boolean allowed = rateLimitService.tryAcquire("service:" + service.getId(),
                service.getMaxTasksPerSecond() == null ? 1000 : service.getMaxTasksPerSecond().doubleValue(), 10);
        if (!allowed) {
            return new FetchJobsResponse(List.of(), 0);
        }

        // Step 4: Dispatch parallel Zeebe ActivateJobs commands (one per valid topic
        // type)
        int effectiveMaxJobs = maxJobs == null ? worker.getMaxJobs() : Math.min(maxJobs, 100);
        long timeoutMs = jobTimeoutMs == null ? worker.getJobTimeoutMs() : jobTimeoutMs;
        Duration timeout = Duration.ofMillis(timeoutMs);

        List<ActivatedJobResult> allActivated = new ArrayList<>();
        for (String topicName : validTopics) {
            List<ActivatedJobResult> activated = zeebeCommandService.activateJobs(topicName, effectiveMaxJobs, workerId,
                    timeout);
            allActivated.addAll(activated);
            if (allActivated.size() >= effectiveMaxJobs)
                break;
        }
        List<ActivatedJobResult> truncated = allActivated.stream().limit(effectiveMaxJobs).collect(Collectors.toList());

        // Step 5: Upsert shadow database records for each newly locked job
        List<ActivatedJobDto> dtoList = new ArrayList<>();
        for (ActivatedJobResult activated : truncated) {
            upsertLockedJob(activated, principal.getId(), workerId, service.getEnvironmentId());
            dtoList.add(new ActivatedJobDto(activated.jobKey(), activated.type(),
                    processInstanceRepository.findByZeebeProcessInstanceKey(activated.processInstanceKey())
                            .map(pi -> pi.getId()).orElse(null),
                    activated.bpmnProcessId(),
                    activated.elementId(),
                    activated.elementName(),
                    activated.variables(),
                    activated.deadline(),
                    activated.retries()));
        }

        // Step 6: Atomically increment active concurrency count in Redis
        dtoList.forEach(j -> rateLimitService.incrementConcurrency("service:" + service.getId()));

        return new FetchJobsResponse(dtoList, dtoList.size());
    }

    @Override
    @Transactional
    public CompleteJobResponse completeJob(String apiKey, String environment, Long jobKey, CompleteJobRequest request) {
        // Step 1: Authenticate the service credentials
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);

        // Step 2: Dispatch the synchronous CompleteJob command to the Zeebe broker
        zeebeCommandService.completeJob(jobKey, request.getVariables());

        // Step 3: Update the local shadow job state to completed using Instant.now()
        JobEntity job = jobRepository.findByZeebeJobKey(jobKey)
                .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Job not found"));
        job.setStatus("completed");
        job.setCompletedAt(Instant.now());
        job.setProcessingDurationMs(
                (int) java.time.Duration.between(job.getCreatedAt(), Instant.now()).toMillis());
        jobRepository.save(job);

        // Step 4: Decrement Redis-backed concurrency counter on completion
        rateLimitService.decrementConcurrency("service:" + principal.getId());

        // Step 5: Construct response payload converting completedAt to Instant
        // via Builder
        return CompleteJobResponse.builder()
                .jobKey(jobKey)
                .status("completed")
                .completedAt(job.getCompletedAt() != null ? job.getCompletedAt() : null)
                .build();
    }

    @Override
    @Transactional
    public FailJobResponse failJob(String apiKey, String environment, Long jobKey, FailJobRequest request) {
        // Step 1: Authenticate and retrieve matching job entity and config
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);
        JobEntity job = jobRepository.findByZeebeJobKey(jobKey)
                .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Job not found"));
        TopicConfigEntity topicConfig = topicConfigRepository.findByTopicId(job.getTopicId()).orElse(null);

        // Step 2: Compute the retries count remaining
        int currentRemaining = job.getRetryRemaining() != null ? job.getRetryRemaining()
                : (topicConfig != null ? topicConfig.getRetryMaxCount() : 0);
        int retriesRemaining = Math.max(0, currentRemaining - 1);

        // Step 3: Compute backoff strategy delay values
        Long backoffMs = request.getRetryBackoffMs();
        if (backoffMs == null && topicConfig != null) {
            backoffMs = computeBackoff(topicConfig, job.getRetryCount() + 1);
        }
        Duration backoff = backoffMs == null ? null : Duration.ofMillis(backoffMs);

        // Step 4: Dispatch the FailJob command directly to Zeebe
        zeebeCommandService.failJob(jobKey, retriesRemaining, backoff, request.getErrorMessage());

        // Step 5: Update the local job shadow entity and decrement concurrent count
        job.setStatus(retriesRemaining > 0 ? "pending" : "failed");
        job.setRetryCount(job.getRetryCount() + 1);
        job.setRetryRemaining(retriesRemaining);
        job.setErrorMessage(request.getErrorMessage());
        job.setErrorDetails(request.getErrorDetails());
        jobRepository.save(job);
        rateLimitService.decrementConcurrency("service:" + principal.getId());

        // Step 6: Pre-seed local incident shadow row if retries are fully exhausted
        UUID incidentId = null;
        boolean incidentCreated = retriesRemaining == 0;
        if (incidentCreated) {
            var incident = new com.workflowplatform.core.incident.IncidentEntity();
            incident.setProcessInstanceId(job.getProcessInstanceId());
            incident.setJobId(job.getId());
            incident.setTopicId(job.getTopicId());
            incident.setIncidentType("JOB_NO_RETRIES");
            incident.setIncidentMessage(request.getErrorMessage());
            incident.setStatus("open");
            incident.setRetryAttempts(0);
            incidentId = jobRepository.preSeedIncidentForFailedJob(incident).getId();
        }

        // Step 7: Construct detailed fail job response DTO using raw UUID directly
        return FailJobResponse.builder()
                .jobKey(jobKey)
                .status(job.getStatus())
                .retryRemaining(retriesRemaining)
                .incidentCreated(incidentCreated)
                .incidentId(incidentId)
                .build();
    }

    @Override
    @Transactional
    public ThrowBpmnErrorResponse throwBpmnError(String apiKey, String environment, Long jobKey,
            ThrowBpmnErrorRequest request) {
        // Step 1: Authenticate calling service principal
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);

        // Step 2: Dispatch ThrowError command to the Zeebe broker
        zeebeCommandService.throwBpmnError(jobKey, request.getErrorCode(), request.getErrorMessage(),
                request.getVariables());

        // Step 3: Update local job shadow entity to bpmn_error_thrown status using
        // Instant.now()
        JobEntity job = jobRepository.findByZeebeJobKey(jobKey)
                .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Job not found"));
        job.setStatus("bpmn_error_thrown");
        job.setCompletedAt(Instant.now());
        jobRepository.save(job);
        rateLimitService.decrementConcurrency("service:" + principal.getId());

        // Step 4: Construct and return the BPNN error response payload via Builder
        // converting Instant to Instant
        return ThrowBpmnErrorResponse.builder()
                .jobKey(jobKey)
                .status("bpmn_error_thrown")
                .errorCode(request.getErrorCode())
                .thrownAt(job.getCompletedAt() != null ? job.getCompletedAt() : null)
                .build();
    }

    @Override
    @Transactional
    public HeartbeatResponse heartbeat(String apiKey, String environment, HeartbeatRequest request) {
        // Step 1: Authenticate the service credentials
        CurrentServicePrincipal principal = apiKeyPrincipalResolver.resolve(apiKey);

        // Step 2: Refresh the worker TTL in the Redis registry directly
        workerRegistryService.refreshTtl(request.getWorkerId());

        // Step 3: Update the service heartbeat metadata timestamp and status
        updateHeartbeat(principal.getId());

        // Step 4: Handle lock deadline extensions for currently locked jobs
        int extendedCount = 0;
        if (request.getActiveJobKeys() != null) {
            for (Long jobKey : request.getActiveJobKeys()) {
                Optional<JobEntity> jobOpt = jobRepository.findByZeebeJobKey(jobKey);
                if (jobOpt.isEmpty() || jobOpt.get().getLockExpiryTime() == null)
                    continue;
                JobEntity job = jobOpt.get();

                // Convert Instant to Instant to safely perform Duration evaluation
                long totalMs = Duration.between(job.getCreatedAt(), job.getLockExpiryTime()).toMillis();
                long remainingMs = Duration.between(Instant.now(), job.getLockExpiryTime()).toMillis();
                if (totalMs > 0 && (double) remainingMs / totalMs < DEADLINE_EXTENSION_THRESHOLD) {
                    TopicConfigEntity config = topicConfigRepository.findByTopicId(job.getTopicId()).orElse(null);
                    long lockMs = config != null ? config.getLockTimeoutMs() : DEFAULT_JOB_TIMEOUT_MS;
                    zeebeCommandService.updateJobTimeout(jobKey, Duration.ofMillis(lockMs));
                    job.setLockExpiryTime(Instant.now().plus(Duration.ofMillis(lockMs)));
                    jobRepository.save(job);
                    extendedCount++;
                }
            }
        }

        // Step 5: Construct and return acknowledged heartbeat response DTO
        HeartbeatResponse response = new HeartbeatResponse();
        response.setAcknowledged(true);
        response.setExtendedDeadlinesCount(extendedCount);
        response.setServerTimestamp(Instant.now());
        return response;
    }

    // ---------------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------------

    private void updateHeartbeat(UUID serviceId) {
        // Step 1: Update service heartbeat and connection status using Instant.now()
        serviceRepository.findById(serviceId).ifPresent(service -> {
            service.setLastHeartbeatAt(Instant.now());
            service.setConnectionStatus("online");
            serviceRepository.save(service);
        });
    }

    private void upsertLockedJob(ActivatedJobResult activated, UUID serviceId, String workerId, UUID environmentId) {
        // Step 1: Fetch job from DB or instantiate a new one to shadow the active lock
        JobEntity job = jobRepository.findByZeebeJobKey(activated.jobKey()).orElseGet(JobEntity::new);
        job.setZeebeJobKey(activated.jobKey());
        job.setElementInstanceKey(activated.elementInstanceKey());
        job.setProcessInstanceId(processInstanceRepository.findByZeebeProcessInstanceKey(activated.processInstanceKey())
                .map(pi -> pi.getId()).orElse(null));
        job.setTopicId(topicRepository.findByEnvironmentIdAndName(environmentId, activated.type())
                .map(TopicEntity::getId).orElse(null));
        job.setActivityId(activated.elementId());
        job.setActivityName(activated.elementName());
        job.setStatus("locked");
        job.setLockedByServiceId(serviceId);
        job.setLockExpiryTime(activated.deadline());
        job.setWorkerInstanceId(workerId);
        job.setRetryRemaining(activated.retries());
        jobRepository.save(job);
    }

    private long computeBackoff(TopicConfigEntity config, int attempt) {
        // Step 1: Compute delay ms according to the configured strategy (fixed vs
        // exponential)
        if ("fixed".equals(config.getRetryBackoffStrategy())) {
            return config.getRetryInitialIntervalMs();
        }
        double multiplier = config.getRetryBackoffMultiplier() == null ? 2.0
                : config.getRetryBackoffMultiplier().doubleValue();
        long interval = (long) (config.getRetryInitialIntervalMs() * Math.pow(multiplier, attempt));
        return config.getRetryMaxIntervalMs() != null ? Math.min(interval, config.getRetryMaxIntervalMs()) : interval;
    }
}