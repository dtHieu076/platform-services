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
import com.yourplatform.core.incident.IncidentCommentEntity;
import com.yourplatform.core.incident.IncidentCommentRepository;
import java.time.Instant;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Service implementation for Zeebe incidents.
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
            Instant createdAfter, Instant createdBefore,
            String sortBy, String sortDir) {
        // Step 1: Resolve environment context and user scope bounds
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Step 2: Build specification for dynamic query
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

        // Step 3: Run database query with dynamic sorting and pagination
        String sortField = (sortBy == null || sortBy.isBlank()) ? "createdAt" : toCamelCase(sortBy);
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        var pageResult = incidentRepository.findAll(spec,
                PageRequest.of(page - 1, pageSize, Sort.by(direction, sortField)));
        return PageResponse.fromPage(pageResult, incidentRepository::toListItemResponse);
    }

    @Override
    public IncidentDetailResponse getById(String environment, UUID id) {
        // Step 1: Resolve environment and check user permission scopes
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);

        // Step 2: Construct initial response mapping
        IncidentDetailResponse response = incidentRepository.toDetailResponse(incident);

        // Step 3: Map and append detailed comments
        List<IncidentDetailResponse.CommentItem> comments = incidentCommentRepository
                .findByIncidentIdOrderByCreatedAtAsc(id).stream()
                .map(c -> {
                    UserEntity user = userRepository.findById(c.getCommentedBy()).orElse(null);
                    return IncidentDetailResponse.CommentItem.builder()
                            .id(c.getId())
                            .comment(c.getComment())
                            .commentedBy(user != null ? user.getDisplayName() : c.getCommentedBy().toString())
                            .createdAt(c.getCreatedAt() != null ? c.getCreatedAt() : null)
                            .build();
                })
                .toList();
        response.setComments(comments);

        // Step 4: Map and append related job details if present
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
        // Step 1: Retrieve context entity and assert state and permissions
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);
        if ("resolved".equals(incident.getStatus())) {
            throw BusinessException.of(ErrorCode.INCIDENT_ALREADY_RESOLVED, "Incident already resolved");
        }

        // Step 2: Request execution retry from Zeebe broker
        performRetry(incident);

        // Step 3: Update local entity metadata metrics
        incident.setRetryAttempts(incident.getRetryAttempts() + 1);
        incident.setLastRetryAt(Instant.now());
        incidentRepository.save(incident);

        // Step 4: Persist operation comments if provided
        if (request != null && request.getNote() != null) {
            IncidentCommentEntity comment = new IncidentCommentEntity();
            comment.setIncidentId(id);
            comment.setComment(request.getNote());
            comment.setCommentedBy(authContextService.requireCurrentUser().getId());
            comment.setCreatedAt(Instant.now());
            incidentCommentRepository.save(comment);
        }

        // Step 5: Save audit log entries for tracking
        CurrentUser currentUser = authContextService.requireCurrentUser();
        auditLogWriter.write(environmentId, "incident.retry", "incident", id.toString(), incident.getIncidentType(),
                null, Map.of("retryAttempts", incident.getRetryAttempts()), request == null ? null : request.getNote());

        return Map.of("incidentId", id, "retryTriggered", true, "retryAttemptNumber", incident.getRetryAttempts(),
                "triggeredBy", currentUser.getId(), "triggeredAt", Instant.now());
    }

    @Override
    @Transactional
    public Map<String, Object> bulkRetry(String environment, BulkRetryIncidentRequest request) {
        // Step 1: Check environment contexts and build target criteria
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        Specification<IncidentEntity> spec = buildBulkRetrySpec(request, scopeTeamIds);

        // Step 2: Count target elements to decide execution strategy
        long estimatedCount = incidentRepository.count(spec);

        if (estimatedCount > BULK_RETRY_ASYNC_THRESHOLD) {
            // Step 3a: Async branch - Initialize and persist background bulk processing job
            BackgroundJobEntity job = new BackgroundJobEntity();
            job.setJobType("bulk_retry");
            job.setStatus("queued");

            // Step 3.1: Serialize request filter metadata to a raw map format
            Map<String, Object> filterMap = request.getFilters() != null
                    ? objectMapper.convertValue(request.getFilters(), Map.class)
                    : Map.of();

            // Step 3.2: Write job payload structure details for JSONB execution
            // compatibility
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

        // Step 3b: Sync branch - Run retries sequentially in the current thread context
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

        // Step 4: Write metrics outcomes to audit tracking
        auditLogWriter.write(environmentId, "incident.bulk_retry", "incident", "bulk", null,
                null, Map.of("total", incidents.size(), "successCount", successCount, "failCount", failCount),
                request.getNote());

        return Map.of("total", incidents.size(), "successCount", successCount, "failCount", failCount);
    }

    @Override
    @Transactional
    public IncidentDetailResponse resolve(String environment, UUID id, ResolveIncidentRequest request) {
        // Step 1: Validate targeting entity and scope preconditions
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);
        if ("resolved".equals(incident.getStatus())) {
            throw BusinessException.of(ErrorCode.INCIDENT_ALREADY_RESOLVED, "Incident already resolved");
        }

        // Step 2: Persist state changes locally, skipping direct Zeebe interaction
        CurrentUser currentUser = authContextService.requireCurrentUser();
        incident.setStatus("resolved");
        incident.setResolvedAt(Instant.now());
        incident.setResolvedBy(currentUser.getId());
        incident.setResolutionNote(request.getResolutionNote());
        incidentRepository.save(incident);

        // Step 3: Publish notification details to audit and messaging bus
        auditLogWriter.write(environmentId, "incident.resolve", "incident", id.toString(), incident.getIncidentType(),
                Map.of("status", "open"), Map.of("status", "resolved"), request.getResolutionNote());
        kafkaProducerService.publish(new IncidentResolvedEvent(environmentId, id, incident.getProcessInstanceId()));

        return incidentRepository.toDetailResponse(incident);
    }

    @Override
    @Transactional
    public IncidentDetailResponse addComment(String environment, UUID id, String content) {
        // Step 1: Validate targeted context parameters
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);

        // Step 2: Build and store new incident comment
        CurrentUser currentUser = authContextService.requireCurrentUser();
        IncidentCommentEntity comment = new IncidentCommentEntity();
        comment.setIncidentId(id);
        comment.setComment(content);
        comment.setCommentedBy(currentUser.getId());
        comment.setCreatedAt(Instant.now());
        incidentCommentRepository.save(comment);

        // Step 3: Write comment record log to audit trail
        auditLogWriter.write(environmentId, "incident.comment_add", "incident", id.toString(),
                incident.getIncidentType(), null, Map.of("comment", content), null);

        return getById(environment, id);
    }

    @Override
    @Transactional
    public void deleteComment(String environment, UUID id, UUID commentId) {
        // Step 1: Load related context details and enforce user scope rules
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);

        // Step 2: Retrieve target element and verify dependency checks
        IncidentCommentEntity comment = incidentCommentRepository.findById(commentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Không tìm thấy bình luận"));

        if (!comment.getIncidentId().equals(id)) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Bình luận không thuộc sự cố này");
        }

        // Step 3: Enforce permissions (comment author or Platform Admin only)
        CurrentUser currentUser = authContextService.requireCurrentUser();
        if (!comment.getCommentedBy().equals(currentUser.getId()) && !currentUser.isPlatformAdmin()) {
            throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Bạn không có quyền xóa bình luận này");
        }

        // Step 4: Perform database deletion and record transaction logs
        incidentCommentRepository.delete(comment);

        auditLogWriter.write(environmentId, "incident.comment_delete", "incident", id.toString(),
                incident.getIncidentType(), Map.of("commentId", commentId), null, null);
    }

    @Override
    @Transactional
    public void executeBackgroundBulkRetry(UUID environmentId, Map<String, Object> filtersMap,
            List<UUID> scopeTeamIdsList, String note) {
        // Step 1: Map inputs and prepare criteria specs
        Set<UUID> scopeTeamIds = scopeTeamIdsList == null || scopeTeamIdsList.isEmpty() ? null
                : new HashSet<>(scopeTeamIdsList);

        BulkRetryIncidentRequest.Filters filters = objectMapper.convertValue(filtersMap,
                BulkRetryIncidentRequest.Filters.class);
        BulkRetryIncidentRequest request = BulkRetryIncidentRequest.builder()
                .filters(filters)
                .note(note)
                .build();

        Specification<IncidentEntity> spec = buildBulkRetrySpec(request, scopeTeamIds);
        List<IncidentEntity> incidents = incidentRepository.findAll(spec);

        // Step 2: Process retries sequentially in background context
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

        // Step 3: Write finalized operation statistics into system audit log
        auditLogWriter.write(environmentId, "incident.bulk_retry_background_completed", "incident", "bulk_async",
                null, null, Map.of("total", incidents.size(), "successCount", successCount, "failCount", failCount),
                note);
    }

    private void performRetry(IncidentEntity incident) {
        // Step 1: Handle job-linked incident logic by increasing Zeebe retries
        if (incident.getJobId() != null) {
            JobEntity job = jobRepository.findById(incident.getJobId())
                    .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Related job not found"));
            zeebeCommandService.updateJobRetries(job.getZeebeJobKey(), 1);
            return;
        }
        // Step 2: Handle non-job direct incident resolution on Zeebe broker
        zeebeCommandService.resolveIncident(incident.getZeebeIncidentKey());
    }

    private Specification<IncidentEntity> buildBulkRetrySpec(BulkRetryIncidentRequest request, Set<UUID> scopeTeamIds) {
        // Step 1: Set core base criteria representing unresolved incidents
        Specification<IncidentEntity> spec = (root, query, cb) -> cb.equal(root.get("status"), "open");
        if (scopeTeamIds != null) {
            List<UUID> allowedProcessIds = processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);
            List<UUID> allowedInstanceIds = incidentRepository
                    .findInstanceIdsByProcessDefinitionIdIn(allowedProcessIds);
            spec = spec.and((root, query, cb) -> root.get("processInstanceId").in(allowedInstanceIds));
        }

        // Step 2: Apply optional dynamic input filter arguments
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
        // Step 1: Load incident entity or throw descriptive missing exception
        return incidentRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.INCIDENT_NOT_FOUND, "Incident not found"));
    }

    private void assertScope(IncidentEntity incident) {
        // Step 1: Verify user team ownership matches target resource
        UUID processDefinitionId = incidentRepository.resolveProcessDefinitionId(incident.getProcessInstanceId());
        var pd = processDefinitionRepository.findById(processDefinitionId).orElseThrow();
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, pd.getOwnerTeamId());
    }

    private String toCamelCase(String snake) {
        if (snake == null || snake.isBlank()) {
            return null;
        }
        String[] parts = snake.split("_");
        StringBuilder sb = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
        }
        return sb.toString();
    }
}