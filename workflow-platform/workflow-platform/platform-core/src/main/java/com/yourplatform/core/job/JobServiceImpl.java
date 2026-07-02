package com.yourplatform.core.job;

import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.common.scope.ScopeGuard;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import com.yourplatform.core.job.dto.JobResponse;
import com.yourplatform.core.processdefinition.ProcessDefinitionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Implements UC-24 (pending/locked jobs) and UC-32 (job history), read-only against the "jobs" shadow table. */
@Service
@RequiredArgsConstructor
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;
    private final ProcessDefinitionRepository processDefinitionRepository;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;

    @Override
    public PageResponse<JobResponse> list(String environment, Integer page, Integer pageSize, List<String> status,
            UUID topicId, String topicName, UUID processDefinitionId, UUID processInstanceId,
            UUID lockedByServiceId, OffsetDateTime createdAfter, OffsetDateTime createdBefore,
            String sortBy, String sortDir) {
        // Step 1: resolve environment and scope
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Step 2: default status filter per UC-24 (pending/locked) unless caller explicitly asked for history (UC-32)
        List<String> effectiveStatus = (status == null || status.isEmpty()) ? List.of("pending", "locked") : status;

        // Step 3: build dynamic specification joining through process_instances -> process_definitions for scoping
        Specification<JobEntity> spec = (root, query, cb) -> root.get("status").in(effectiveStatus);
        if (scopeTeamIds != null) {
            List<UUID> allowedProcessIds = processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);
            List<UUID> allowedInstanceIds = jobRepository.findInstanceIdsByProcessDefinitionIdIn(allowedProcessIds);
            spec = spec.and((root, query, cb) -> root.get("processInstanceId").in(allowedInstanceIds));
        }
        if (topicId != null) {
            UUID t = topicId;
            spec = spec.and((root, query, cb) -> cb.equal(root.get("topicId"), t));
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

        // Step 4: execute paginated query and map to response DTOs (repository enriches topic/service names via projection)
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        var pageResult = jobRepository.findAll(spec, PageRequest.of(page - 1, pageSize, Sort.by(direction, sortBy)));

        return PageResponse.fromPage(pageResult, jobRepository::toResponse);
    }
}
