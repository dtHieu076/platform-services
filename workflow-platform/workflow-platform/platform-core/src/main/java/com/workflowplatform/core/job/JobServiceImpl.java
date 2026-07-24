package com.workflowplatform.core.job;

import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.common.scope.ScopeGuard;
import com.workflowplatform.core.incident.IncidentRepository;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.security.CurrentUser;
import com.workflowplatform.core.job.dto.JobResponse;
import com.workflowplatform.core.processdefinition.ProcessDefinitionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;
    private final ProcessDefinitionRepository processDefinitionRepository;
    private final IncidentRepository incidentRepository;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<JobResponse> list(
            String environment, Integer page, Integer pageSize, List<String> status,
            UUID topicId, String topicName, UUID processDefinitionId, UUID processInstanceId,
            UUID lockedByServiceId, Instant createdAfter, Instant createdBefore,
            String sortBy, String sortDir) {

        // Step 1: Resolve context & security scoping
        environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Step 2: Fallback to default filters if status is empty (UC-24)
        List<String> effectiveStatus = (status == null || status.isEmpty()) ? List.of("pending", "locked") : status;

        // Step 3: Construct dynamic query criteria
        Specification<JobEntity> spec = (root, query, cb) -> root.get("status").in(effectiveStatus);

        if (scopeTeamIds != null) {
            List<UUID> allowedProcessIds = processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);
            List<UUID> allowedInstanceIds = jobRepository.findInstanceIdsByProcessDefinitionIdIn(allowedProcessIds);
            spec = spec.and((root, query, cb) -> root.get("processInstanceId").in(allowedInstanceIds));
        }
        if (topicId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("topicId"), topicId));
        }
        if (processInstanceId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("processInstanceId"), processInstanceId));
        }
        if (lockedByServiceId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("lockedByServiceId"), lockedByServiceId));
        }
        if (createdAfter != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), createdAfter));
        }
        if (createdBefore != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), createdBefore));
        }

        // Step 4: Pagination execution & data projection
        String sortField = (sortBy == null || sortBy.isBlank()) ? "createdAt" : toCamelCase(sortBy);
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;

        var pageResult = jobRepository.findAll(spec, PageRequest.of(page - 1, pageSize, Sort.by(direction, sortField)));
        return PageResponse.fromPage(pageResult, jobRepository::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public JobResponse getById(String environment, UUID id) {
        // Step 1: Fetch resource details
        environmentResolver.resolve(environment);
        JobEntity job = jobRepository.findById(id)
                .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Job info not found"));

        // Step 2: Validate multi-tenant data isolation / team scope
        UUID processDefinitionId = incidentRepository.resolveProcessDefinitionId(job.getProcessInstanceId());
        var pd = processDefinitionRepository.findById(processDefinitionId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));

        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, pd.getOwnerTeamId());

        return jobRepository.toResponse(job);
    }

    private String toCamelCase(String snake) {
        if (snake == null || snake.isBlank())
            return null;
        if (!snake.contains("_"))
            return snake;

        String[] parts = snake.split("_");
        StringBuilder sb = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            if (!parts[i].isEmpty()) {
                sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
            }
        }
        return sb.toString();
    }
}