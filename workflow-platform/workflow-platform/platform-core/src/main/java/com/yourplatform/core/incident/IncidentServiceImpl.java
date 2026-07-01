package com.yourplatform.core.incident;

import com.yourplatform.core.backgroundjob.BackgroundJobEntity;
import com.yourplatform.core.backgroundjob.BackgroundJobRepository;
import com.yourplatform.core.common.audit.AuditLogWriter;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.common.scope.ScopeGuard;
import com.yourplatform.core.infrastructure.kafka.KafkaProducerService;
import com.yourplatform.core.infrastructure.kafka.events.IncidentResolvedEvent;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import com.yourplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.yourplatform.core.incident.dto.*;
import com.yourplatform.core.job.JobEntity;
import com.yourplatform.core.job.JobRepository;
import com.yourplatform.core.processdefinition.ProcessDefinitionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
* Implements UC-25 -> UC-29. UC-27/UC-28 retry logic branches on whether an
* incident is job-linked (UpdateJobRetriesCommand) or not (ResolveIncidentCommand),
* per DB spec section 5.
*/
@Service
@RequiredArgsConstructor
public class IncidentServiceImpl implements IncidentService {

    private static final long BULK_RETRY_ASYNC_THRESHOLD = 100;

    private final IncidentRepository incidentRepository;
    private final IncidentCommentRepository incidentCommentRepository;
    private final JobRepository jobRepository;
    private final ProcessDefinitionRepository processDefinitionRepository;
    private final BackgroundJobRepository backgroundJobRepository;

    private final ZeebeCommandService zeebeCommandService;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;
    private final KafkaProducerService kafkaProducerService;
    private final ObjectMapper objectMapper;

    @Override
    public PageResponse<IncidentListItemResponse> list(String environment, Integer page, Integer pageSize, String status,
        UUID processDefinitionId, UUID topicId, String incidentType,
        OffsetDateTime createdAfter, OffsetDateTime createdBefore,
        String sortBy, String sortDir) {
        // Step 1: resolve environment and scope
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Step 2: build dynamic specification
        Specification<IncidentEntity> spec = (root, query, cb) -> cb.equal(root.get("status"), status == null ? "open" : status);
        if (scopeTeamIds != null) {
            List<UUID> allowedProcessIds = processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);
            List<UUID> allowedInstanceIds = incidentRepository.findInstanceIdsByProcessDefinitionIdIn(allowedProcessIds);
            spec = spec.and((root, query, cb) - > root.get("processInstanceId").in(allowedInstanceIds));
        }
        if (processDefinitionId != null) {
            List<UUID> instanceIds = incidentRepository.findInstanceIdsByProcessDefinitionIdIn(List.of(processDefinitionId));
            spec = spec.and((root, query, cb) - > root.get("processInstanceId").in(instanceIds));
        }
        if (topicId != null) {
            spec = spec.and((root, query, cb) - > cb.equal(root.get("topicId"), topicId));
        }
        if (incidentType != null) {
            spec = spec.and((root, query, cb) - > cb.equal(root.get("incidentType"), incidentType));
        }
        if (createdAfter != null) {
            spec = spec.and((root, query, cb) - > cb.greaterThanOrEqualTo(root.get("createdAt"), createdAfter));
        }
        if (createdBefore != null) {
            spec = spec.and((root, query, cb) - > cb.lessThanOrEqualTo(root.get("createdAt"), createdBefore));
        }

        // Step 3: execute and map (repository projection enriches process/topic/element names)
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        var pageResult = incidentRepository.findAll(spec, PageRequest.of(page - 1, pageSize, Sort.by(direction, sortBy)));
        return PageResponse.fromPage(pageResult, incidentRepository::toListItemResponse);
    }

    @Override
    public IncidentDetailResponse getById(String environment, UUID id) {
        // Step 1: load and scope-check
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);

        // Step 2: assemble the detail DTO (comments + related job)
        IncidentDetailResponse response = incidentRepository.toDetailResponse(incident);
        response.setComments(incidentCommentRepository.findByIncidentIdOrderByCreatedAtAsc(id));
        if (incident.getJobId() != null) {
            jobRepository.findById(incident.getJobId()).ifPresent(job -> response.setRelatedJob(jobRepository.toRelatedJobDto(job)));
        }
        return response;
    }

    @Override
    @Transactional
    public Map<String, Object> retry(String environment, UUID id, RetryIncidentRequest request) {
        // Step 1: load, scope-check, validate state
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);
        if ("resolved".equals(incident.getStatus())) {
            throw BusinessException.of(ErrorCode.INCIDENT_ALREADY_RESOLVED, "Incident already resolved");
        }

        // Step 2: dispatch to Zeebe using the correct branch
        performRetry(incident);

        // Step 3: bump retry counters and optionally log the note
        incident.setRetryAttempts(incident.getRetryAttempts() + 1);
        incident.setLastRetryAt(OffsetDateTime.now());
        incidentRepository.save(incident);
        if (request != null && request.getNote() != null) {
            IncidentCommentEntity comment = new IncidentCommentEntity();
            comment.setIncidentId(id);
            comment.setComment(request.getNote());
            comment.setCommentedBy(authContextService.requireCurrentUser().getId());
            comment.setCreatedAt(OffsetDateTime.now());
            incidentCommentRepository.save(comment);
        }

        // Step 4: audit log — note the incident only truly closes once Sync Consumer processes INCIDENT_RESOLVED
        CurrentUser currentUser = authContextService.requireCurrentUser();
        auditLogWriter.write(environmentId, "incident.retry", "incident", id.toString(), incident.getIncidentType(),
            null, Map.of("retryAttempts", incident.getRetryAttempts()), request == null ? null : request.getNote());

        return Map.of("incidentId", id, "retryTriggered", true, "retryAttemptNumber", incident.getRetryAttempts(),
            "triggeredBy", currentUser.getId(), "triggeredAt", OffsetDateTime.now());
    }

    @Override
    @Transactional
    public Map<String, Object> bulkRetry(String environment, BulkRetryIncidentRequest request) {
        // Step 1: resolve environment and scope-restricted filter
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        Specification<IncidentEntity> spec = buildBulkRetrySpec(request, scopeTeamIds);

        // Step 2: estimate the affected count
        long estimatedCount = incidentRepository.count(spec);

        if (estimatedCount > BULK_RETRY_ASYNC_THRESHOLD) {
            // Step 3a: large batch — enqueue an async background job, processed by BulkRetryWorker
            BackgroundJobEntity job = new BackgroundJobEntity();
            job.setJobType("bulk_retry");
            job.setStatus("queued");
            job.setPayload(writeJson(Map.of("environmentId", environmentId, "filters", request.getFilters(),
                        "note", request.getNote(), "scopeTeamIds", scopeTeamIds)));
            job.setCreatedBy(currentUser.getId());
            job.setCreatedAt(OffsetDateTime.now());
            backgroundJobRepository.save(job);
            return Map.of("jobId", job.getId(), "status", "queued", "estimatedCount", estimatedCount,
                "message", "Bulk retry job has been queued. Results will be recorded in the audit log.");
        }

        // Step 3b: small batch — process synchronously in this request
        List<IncidentEntity> incidents = incidentRepository.findAll(spec);
        int successCount = 0;
        int failCount = 0;
        for (IncidentEntity incident : incidents) {
            try {
                performRetry(incident);
                incident.setRetryAttempts(incident.getRetryAttempts() + 1);
                incident.setLastRetryAt(OffsetDateTime.now());
                incidentRepository.save(incident);
                successCount++;
            }
            catch (Exception ex) {
                failCount++;
            }
        }
        auditLogWriter.write(environmentId, "incident.bulk_retry", "incident", "bulk", null,
            null, Map.of("total", incidents.size(), "successCount", successCount, "failCount", failCount), request.getNote());

        return Map.of("total", incidents.size(), "successCount", successCount, "failCount", failCount);
    }

    @Override
    @Transactional
    public IncidentDetailResponse resolve(String environment, UUID id, ResolveIncidentRequest request) {
        // Step 1: load, scope-check, validate state
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);
        if ("resolved".equals(incident.getStatus())) {
            throw BusinessException.of(ErrorCode.INCIDENT_ALREADY_RESOLVED, "Incident already resolved");
        }

        // Step 2: platform-only tracking update — deliberately does NOT call Zeebe
        CurrentUser currentUser = authContextService.requireCurrentUser();
        incident.setStatus("resolved");
        incident.setResolvedAt(OffsetDateTime.now());
        incident.setResolvedBy(currentUser.getId());
        incident.setResolutionNote(request.getResolutionNote());
        incidentRepository.save(incident);

        // Step 3: audit log + domain event
        auditLogWriter.write(environmentId, "incident.resolve", "incident", id.toString(), incident.getIncidentType(),
            Map.of("status", "open"), Map.of("status", "resolved"), request.getResolutionNote());
        kafkaProducerService.publish(new IncidentResolvedEvent(environmentId, id, incident.getProcessInstanceId()));

        return incidentRepository.toDetailResponse(incident);
    }

    // ---------------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------------

    private void performRetry(IncidentEntity incident) {
        // Step 1: branch A — job-linked incident, reset retries and let Zeebe auto-resolve
        if (incident.getJobId() != null) {
            JobEntity job = jobRepository.findById(incident.getJobId())
            .orElseThrow(() - > BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Related job not found"));
            zeebeCommandService.updateJobRetries(job.getZeebeJobKey(), 1);
            return;
        }
        // Step 2: branch B — non-job incident (e.g. IO_MAPPING_ERROR), resolve directly after the root cause was fixed
        zeebeCommandService.resolveIncident(incident.getZeebeIncidentKey());
    }

    private Specification<IncidentEntity> buildBulkRetrySpec(BulkRetryIncidentRequest request, Set<UUID> scopeTeamIds) {
        Specification<IncidentEntity> spec = (root, query, cb) -> cb.equal(root.get("status"), "open");
        if (scopeTeamIds != null) {
            List<UUID> allowedProcessIds = processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);
            List<UUID> allowedInstanceIds = incidentRepository.findInstanceIdsByProcessDefinitionIdIn(allowedProcessIds);
            spec = spec.and((root, query, cb) - > root.get("processInstanceId").in(allowedInstanceIds));
        }
        var filters = request.getFilters();
        if (filters.getProcessDefinitionId() != null) {
            List<UUID> instanceIds = incidentRepository.findInstanceIdsByProcessDefinitionIdIn(List.of(filters.getProcessDefinitionId()));
            spec = spec.and((root, query, cb) - > root.get("processInstanceId").in(instanceIds));
        }
        if (filters.getTopicId() != null) {
            spec = spec.and((root, query, cb) - > cb.equal(root.get("topicId"), filters.getTopicId()));
        }
        if (filters.getIncidentType() != null) {
            spec = spec.and((root, query, cb) - > cb.equal(root.get("incidentType"), filters.getIncidentType()));
        }
        if (filters.getCreatedAfter() != null) {
            spec = spec.and((root, query, cb) - > cb.greaterThanOrEqualTo(root.get("createdAt"), filters.getCreatedAfter()));
        }
        if (filters.getCreatedBefore() != null) {
            spec = spec.and((root, query, cb) - > cb.lessThanOrEqualTo(root.get("createdAt"), filters.getCreatedBefore()));
        }
        return spec;
    }

    private IncidentEntity loadOrThrow(UUID environmentId, UUID id) {
        return incidentRepository.findByIdAndEnvironmentId(id, environmentId)
        .orElseThrow(() - > BusinessException.of(ErrorCode.INCIDENT_NOT_FOUND, "Incident not found"));
    }

    private void assertScope(IncidentEntity incident) {
        UUID processDefinitionId = incidentRepository.resolveProcessDefinitionId(incident.getProcessInstanceId());
        var pd = processDefinitionRepository.findById(processDefinitionId).orElseThrow();
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, pd.getOwnerTeamId());
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        }
        catch (Exception ex) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Failed to serialize bulk retry payload");
        }
    }
}
