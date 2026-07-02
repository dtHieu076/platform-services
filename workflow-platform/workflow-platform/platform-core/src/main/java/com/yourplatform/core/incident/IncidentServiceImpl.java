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
import com.yourplatform.core.user.UserEntity;
import com.yourplatform.core.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Service implementation for managing Zeebe incidents.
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
    private final UserRepository userRepository;

    private final ZeebeCommandService zeebeCommandService;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;
    private final KafkaProducerService kafkaProducerService;
    private final ObjectMapper objectMapper;

    @Override
    public PageResponse<IncidentListItemResponse> list(String environment, Integer page, Integer pageSize,
            String status,
            UUID processDefinitionId, UUID topicId, String incidentType,
            OffsetDateTime createdAfter, OffsetDateTime createdBefore,
            String sortBy, String sortDir) {
        // Step 1: Resolve the environment context and fetch current user details
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Step 2: Build the dynamic specification for loading incident records
        Specification<IncidentEntity> spec = (root, query, cb) -> cb.equal(root.get("status"),
                status == null ? "open" : status);
        if (scopeTeamIds != null) {
            List<UUID> allowedProcessIds = processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);
            List<UUID> allowedInstanceIds = incidentRepository
                    .findInstanceIdsByProcessDefinitionIdIn(allowedProcessIds);
            spec = spec.and((root, query, cb) -> root.get("processInstanceId").in(allowedInstanceIds));
        }
        if (processDefinitionId != null) {
            List<UUID> instanceIds = incidentRepository
                    .findInstanceIdsByProcessDefinitionIdIn(List.of(processDefinitionId));
            spec = spec.and((root, query, cb) -> root.get("processInstanceId").in(instanceIds));
        }
        if (topicId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("topicId"), topicId));
        }
        if (incidentType != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("incidentType"), incidentType));
        }
        if (createdAfter != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), createdAfter));
        }
        if (createdBefore != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), createdBefore));
        }

        // Step 3: Run the database query with sorting parameters
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        var pageResult = incidentRepository.findAll(spec,
                PageRequest.of(page - 1, pageSize, Sort.by(direction, sortBy)));
        return PageResponse.fromPage(pageResult, incidentRepository::toListItemResponse);
    }

    @Override
    public IncidentDetailResponse getById(String environment, UUID id) {
        // Step 1: Resolve environment and perform authorization checks
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);

        // Step 2: Build the initial detailed response payload
        IncidentDetailResponse response = incidentRepository.toDetailResponse(incident);

        // Step 3: Map domain comment entities into API CommentItem objects with
        // resolved display names
        List<IncidentDetailResponse.CommentItem> comments = incidentCommentRepository
                .findByIncidentIdOrderByCreatedAtAsc(id).stream()
                .map(c -> {
                    UserEntity user = userRepository.findById(c.getCommentedBy()).orElse(null);
                    return IncidentDetailResponse.CommentItem.builder()
                            .id(c.getId())
                            .comment(c.getComment())
                            .commentedBy(user != null ? user.getDisplayName() : c.getCommentedBy().toString())
                            .createdAt(c.getCreatedAt() != null ? c.getCreatedAt().atOffset(ZoneOffset.UTC) : null)
                            .build();
                })
                .toList();
        response.setComments(comments);

        // Step 4: Map related job details into typed RelatedJob objects if associated
        if (incident.getJobId() != null) {
            jobRepository.findById(incident.getJobId()).ifPresent(job -> {
                IncidentDetailResponse.RelatedJob relatedJob = IncidentDetailResponse.RelatedJob.builder()
                        .jobId(job.getId())
                        .zeebeJobKey(job.getZeebeJobKey())
                        .status(job.getStatus())
                        .retryRemaining(job.getRetryRemaining())
                        .errorMessage(job.getErrorMessage())
                        .errorDetails(job.getErrorDetails())
                        .build();
                response.setRelatedJob(relatedJob);
            });
        }
        return response;
    }

    @Override
    @Transactional
    public Map<String, Object> retry(String environment, UUID id, RetryIncidentRequest request) {
        // Step 1: Resolve environment, retrieve targeted entity and verify permissions
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);
        if ("resolved".equals(incident.getStatus())) {
            throw BusinessException.of(ErrorCode.INCIDENT_ALREADY_RESOLVED, "Incident already resolved");
        }

        // Step 2: Dispatch the retry request to the Zeebe broker
        performRetry(incident);

        // Step 3: Update local entity retry stats using Instant
        incident.setRetryAttempts(incident.getRetryAttempts() + 1);
        incident.setLastRetryAt(Instant.now());
        incidentRepository.save(incident);

        // Step 4: Persist operator comments if present
        if (request != null && request.getNote() != null) {
            IncidentCommentEntity comment = new IncidentCommentEntity();
            comment.setIncidentId(id);
            comment.setComment(request.getNote());
            comment.setCommentedBy(authContextService.requireCurrentUser().getId());
            comment.setCreatedAt(Instant.now());
            incidentCommentRepository.save(comment);
        }

        // Step 5: Write creation events to the system audit trail
        CurrentUser currentUser = authContextService.requireCurrentUser();
        auditLogWriter.write(environmentId, "incident.retry", "incident", id.toString(), incident.getIncidentType(),
                null, Map.of("retryAttempts", incident.getRetryAttempts()), request == null ? null : request.getNote());

        return Map.of("incidentId", id, "retryTriggered", true, "retryAttemptNumber", incident.getRetryAttempts(),
                "triggeredBy", currentUser.getId(), "triggeredAt", OffsetDateTime.now());
    }

    @Override
    @Transactional
    public Map<String, Object> bulkRetry(String environment, BulkRetryIncidentRequest request) {
        // Step 1: Resolve environment and compile permissions-restricted scopes
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        Specification<IncidentEntity> spec = buildBulkRetrySpec(request, scopeTeamIds);

        // Step 2: Count targeted incident scope records
        long estimatedCount = incidentRepository.count(spec);

        if (estimatedCount > BULK_RETRY_ASYNC_THRESHOLD) {
            // Step 3a: Async branch - Instantiate and save a background job for bulk
            // processing
            BackgroundJobEntity job = new BackgroundJobEntity();
            job.setJobType("bulk_retry");
            job.setStatus("queued");

            // Step 3.1: Convert nested Filters class safely to Jackson-compatible Map
            // structure
            Map<String, Object> filterMap = request.getFilters() != null
                    ? objectMapper.convertValue(request.getFilters(), Map.class)
                    : Map.of();

            // Step 3.2: Assign map payload directly to support JSONB column structure
            job.setPayload(Map.of(
                    "environmentId", environmentId.toString(),
                    "filters", filterMap,
                    "note", request.getNote() != null ? request.getNote() : "",
                    "scopeTeamIds",
                    scopeTeamIds != null ? scopeTeamIds.stream().map(UUID::toString).toList() : List.of()));

            job.setCreatedBy(currentUser.getId());
            job.setCreatedAt(Instant.now());
            backgroundJobRepository.save(job);

            return Map.of("jobId", job.getId(), "status", "queued", "estimatedCount", estimatedCount,
                    "message", "Bulk retry job has been queued. Results will be recorded in the audit log.");
        }

        // Step 3b: Sync branch - Loop and execute retry requests sequentially
        List<IncidentEntity> incidents = incidentRepository.findAll(spec);
        int successCount = 0;
        int failCount = 0;
        for (IncidentEntity incident : incidents) {
            try {
                performRetry(incident);
                incident.setRetryAttempts(incident.getRetryAttempts() + 1);
                incident.setLastRetryAt(Instant.now());
                incidentRepository.save(incident);
                successCount++;
            } catch (Exception ex) {
                failCount++;
            }
        }

        // Step 4: Write outcome stats to the audit trail
        auditLogWriter.write(environmentId, "incident.bulk_retry", "incident", "bulk", null,
                null, Map.of("total", incidents.size(), "successCount", successCount, "failCount", failCount),
                request.getNote());

        return Map.of("total", incidents.size(), "successCount", successCount, "failCount", failCount);
    }

    @Override
    @Transactional
    public IncidentDetailResponse resolve(String environment, UUID id, ResolveIncidentRequest request) {
        // Step 1: Fetch target entity and verify preconditions
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);
        if ("resolved".equals(incident.getStatus())) {
            throw BusinessException.of(ErrorCode.INCIDENT_ALREADY_RESOLVED, "Incident already resolved");
        }

        // Step 2: Apply resolution details directly to DB (bypasses Zeebe)
        CurrentUser currentUser = authContextService.requireCurrentUser();
        incident.setStatus("resolved");
        incident.setResolvedAt(Instant.now());
        incident.setResolvedBy(currentUser.getId());
        incident.setResolutionNote(request.getResolutionNote());
        incidentRepository.save(incident);

        // Step 3: Dispatch update events to audit trail and message bus
        auditLogWriter.write(environmentId, "incident.resolve", "incident", id.toString(), incident.getIncidentType(),
                Map.of("status", "open"), Map.of("status", "resolved"), request.getResolutionNote());
        kafkaProducerService.publish(new IncidentResolvedEvent(environmentId, id, incident.getProcessInstanceId()));

        return incidentRepository.toDetailResponse(incident);
    }

    private void performRetry(IncidentEntity incident) {
        // Step 1: Resolve job-linked incidents by bumping retries
        if (incident.getJobId() != null) {
            JobEntity job = jobRepository.findById(incident.getJobId())
                    .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Related job not found"));
            zeebeCommandService.updateJobRetries(job.getZeebeJobKey(), 1);
            return;
        }
        // Step 2: Resolve non-job incidents directly with Zeebe ResolveIncident command
        zeebeCommandService.resolveIncident(incident.getZeebeIncidentKey());
    }

    private Specification<IncidentEntity> buildBulkRetrySpec(BulkRetryIncidentRequest request, Set<UUID> scopeTeamIds) {
        // Step 1: Compile base specification matching open status
        Specification<IncidentEntity> spec = (root, query, cb) -> cb.equal(root.get("status"), "open");
        if (scopeTeamIds != null) {
            List<UUID> allowedProcessIds = processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);
            List<UUID> allowedInstanceIds = incidentRepository
                    .findInstanceIdsByProcessDefinitionIdIn(allowedProcessIds);
            spec = spec.and((root, query, cb) -> root.get("processInstanceId").in(allowedInstanceIds));
        }

        // Step 2: Apply optional filters from payload
        var filters = request.getFilters();
        if (filters != null) {
            if (filters.getProcessDefinitionId() != null) {
                List<UUID> instanceIds = incidentRepository
                        .findInstanceIdsByProcessDefinitionIdIn(List.of(filters.getProcessDefinitionId()));
                spec = spec.and((root, query, cb) -> root.get("processInstanceId").in(instanceIds));
            }
            if (filters.getTopicId() != null) {
                spec = spec.and((root, query, cb) -> cb.equal(root.get("topicId"), filters.getTopicId()));
            }
            if (filters.getIncidentType() != null) {
                spec = spec.and((root, query, cb) -> cb.equal(root.get("incidentType"), filters.getIncidentType()));
            }
            if (filters.getCreatedAfter() != null) {
                spec = spec.and(
                        (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), filters.getCreatedAfter()));
            }
            if (filters.getCreatedBefore() != null) {
                spec = spec.and(
                        (root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), filters.getCreatedBefore()));
            }
        }
        return spec;
    }

    private IncidentEntity loadOrThrow(UUID environmentId, UUID id) {
        // Step 1: Retrieve incident by ID or fail if missing
        return incidentRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.INCIDENT_NOT_FOUND, "Incident not found"));
    }

    private void assertScope(IncidentEntity incident) {
        // Step 1: Enforce team boundary scopes for loaded entities
        UUID processDefinitionId = incidentRepository.resolveProcessDefinitionId(incident.getProcessInstanceId());
        var pd = processDefinitionRepository.findById(processDefinitionId).orElseThrow();
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, pd.getOwnerTeamId());
    }
}