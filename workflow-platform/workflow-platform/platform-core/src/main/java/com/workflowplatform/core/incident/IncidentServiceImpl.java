package com.workflowplatform.core.incident;

import com.workflowplatform.core.backgroundjob.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.BackgroundJobRepository;
import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.common.scope.ScopeGuard;
import com.workflowplatform.core.common.event.EventPublisher;
import com.workflowplatform.core.common.event.incident.IncidentResolvedEvent;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.security.CurrentUser;
import com.workflowplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.workflowplatform.core.incident.dto.*;
import com.workflowplatform.core.job.JobEntity;
import com.workflowplatform.core.job.JobRepository;
import com.workflowplatform.core.processdefinition.ProcessDefinitionRepository;
import com.workflowplatform.core.user.UserEntity;
import com.workflowplatform.core.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.workflowplatform.core.incident.IncidentCommentEntity;
import com.workflowplatform.core.incident.IncidentCommentRepository;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Service implementation for Zeebe incidents.
 */
@Slf4j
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
    private final EventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    @Override
    public PageResponse<IncidentListItemResponse> list(String environment, Integer page, Integer pageSize,
            String status,
            UUID processDefinitionId, UUID topicId, String incidentType,
            Instant createdAfter, Instant createdBefore,
            String sortBy, String sortDir) {
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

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

        String sortField = (sortBy == null || sortBy.isBlank()) ? "createdAt" : toCamelCase(sortBy);
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        var pageResult = incidentRepository.findAll(spec,
                PageRequest.of(page - 1, pageSize, Sort.by(direction, sortField)));
        return PageResponse.fromPage(pageResult, incidentRepository::toListItemResponse);
    }

    @Override
    public IncidentDetailResponse getById(String environment, UUID id) {
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);

        IncidentDetailResponse response = incidentRepository.toDetailResponse(incident);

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
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);
        if ("resolved".equals(incident.getStatus())) {
            throw BusinessException.of(ErrorCode.INCIDENT_ALREADY_RESOLVED, "Incident already resolved");
        }

        performRetry(incident);

        incident.setRetryAttempts(incident.getRetryAttempts() + 1);
        incident.setLastRetryAt(Instant.now());
        incidentRepository.save(incident);

        if (request != null && request.getNote() != null) {
            IncidentCommentEntity comment = new IncidentCommentEntity();
            comment.setIncidentId(id);
            comment.setComment(request.getNote());
            comment.setCommentedBy(authContextService.requireCurrentUser().getId());
            comment.setCreatedAt(Instant.now());
            incidentCommentRepository.save(comment);
        }

        CurrentUser currentUser = authContextService.requireCurrentUser();
        auditLogWriter.write(environmentId, "incident.retry", "incident", id.toString(), incident.getIncidentType(),
                null, Map.of("retryAttempts", incident.getRetryAttempts()), request == null ? null : request.getNote());

        return Map.of("incidentId", id, "retryTriggered", true, "retryAttemptNumber", incident.getRetryAttempts(),
                "triggeredBy", currentUser.getId(), "triggeredAt", Instant.now());
    }

    @Override
    @Transactional
    public Map<String, Object> bulkRetry(String environment, BulkRetryIncidentRequest request) {
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        Specification<IncidentEntity> spec = buildBulkRetrySpec(request, scopeTeamIds);

        long estimatedCount = incidentRepository.count(spec);

        if (estimatedCount > BULK_RETRY_ASYNC_THRESHOLD) {
            BackgroundJobEntity job = new BackgroundJobEntity();
            job.setJobType("bulk_retry");
            job.setStatus("queued");

            Map<String, Object> filterMap = request.getFilters() != null
                    ? objectMapper.convertValue(request.getFilters(), Map.class)
                    : Map.of();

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

        auditLogWriter.write(environmentId, "incident.bulk_retry", "incident", "bulk", null,
                null, Map.of("total", incidents.size(), "successCount", successCount, "failCount", failCount),
                request.getNote());

        return Map.of("total", incidents.size(), "successCount", successCount, "failCount", failCount);
    }

    @Override
    @Transactional
    public IncidentDetailResponse resolve(String environment, UUID id, ResolveIncidentRequest request) {
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);
        if ("resolved".equals(incident.getStatus())) {
            throw BusinessException.of(ErrorCode.INCIDENT_ALREADY_RESOLVED, "Incident already resolved");
        }

        CurrentUser currentUser = authContextService.requireCurrentUser();
        incident.setStatus("resolved");
        incident.setResolvedAt(Instant.now());
        incident.setResolvedBy(currentUser.getId());
        incident.setResolutionNote(request.getResolutionNote());
        incidentRepository.save(incident);

        auditLogWriter.write(environmentId, "incident.resolve", "incident", id.toString(), incident.getIncidentType(),
                Map.of("status", "open"), Map.of("status", "resolved"), request.getResolutionNote());
        eventPublisher.publish(new IncidentResolvedEvent(environmentId, id, incident.getProcessInstanceId()));

        return incidentRepository.toDetailResponse(incident);
    }

    @Override
    @Transactional
    public IncidentDetailResponse addComment(String environment, UUID id, String content) {
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);

        CurrentUser currentUser = authContextService.requireCurrentUser();
        IncidentCommentEntity comment = new IncidentCommentEntity();
        comment.setIncidentId(id);
        comment.setComment(content);
        comment.setCommentedBy(currentUser.getId());
        comment.setCreatedAt(Instant.now());
        incidentCommentRepository.save(comment);

        auditLogWriter.write(environmentId, "incident.comment_add", "incident", id.toString(),
                incident.getIncidentType(), null, Map.of("comment", content), null);

        return getById(environment, id);
    }

    @Override
    @Transactional
    public void deleteComment(String environment, UUID id, UUID commentId) {
        UUID environmentId = environmentResolver.resolve(environment);
        IncidentEntity incident = loadOrThrow(environmentId, id);
        assertScope(incident);

        IncidentCommentEntity comment = incidentCommentRepository.findById(commentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Không tìm thấy bình luận"));

        if (!comment.getIncidentId().equals(id)) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Bình luận không thuộc sự cố này");
        }

        CurrentUser currentUser = authContextService.requireCurrentUser();
        if (!comment.getCommentedBy().equals(currentUser.getId()) && !currentUser.isPlatformAdmin()) {
            throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Bạn không có quyền xóa bình luận này");
        }

        incidentCommentRepository.delete(comment);

        auditLogWriter.write(environmentId, "incident.comment_delete", "incident", id.toString(),
                incident.getIncidentType(), Map.of("commentId", commentId), null, null);
    }

    @Override
    @Transactional
    public void executeBackgroundBulkRetry(UUID environmentId, Map<String, Object> filtersMap,
            List<UUID> scopeTeamIdsList, String note) {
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

        auditLogWriter.write(environmentId, "incident.bulk_retry_background_completed", "incident", "bulk_async",
                null, null, Map.of("total", incidents.size(), "successCount", successCount, "failCount", failCount),
                note);
    }

    private void performRetry(IncidentEntity incident) {
        if (incident.getJobId() != null) {
            JobEntity job = jobRepository.findById(incident.getJobId())
                    .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Related job not found"));
            zeebeCommandService.updateJobRetries(job.getZeebeJobKey(), 1);
            return;
        }
        zeebeCommandService.resolveIncident(incident.getZeebeIncidentKey());
    }

    private Specification<IncidentEntity> buildBulkRetrySpec(BulkRetryIncidentRequest request, Set<UUID> scopeTeamIds) {
        Specification<IncidentEntity> spec = (root, query, cb) -> cb.equal(root.get("status"), "open");
        if (scopeTeamIds != null) {
            List<UUID> allowedProcessIds = processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);
            List<UUID> allowedInstanceIds = incidentRepository
                    .findInstanceIdsByProcessDefinitionIdIn(allowedProcessIds);
            spec = spec.and((root, query, cb) -> root.get("processInstanceId").in(allowedInstanceIds));
        }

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
        return incidentRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.INCIDENT_NOT_FOUND, "Incident not found"));
    }

    private void assertScope(IncidentEntity incident) {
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
