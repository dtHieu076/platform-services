package com.workflowplatform.core.job.service.impl;

import com.workflowplatform.core.job.dto.request.ListJobsRequest;
import com.workflowplatform.core.job.dto.response.JobDetailResponse;
import com.workflowplatform.core.job.dto.response.JobListItemResponse;
import com.workflowplatform.core.job.dto.response.JobLookupResponse;
import com.workflowplatform.core.job.dto.response.JobPageResponse;
import com.workflowplatform.core.job.entity.JobProjectionEntity;
import com.workflowplatform.core.job.mapper.JobMapper;
import com.workflowplatform.core.job.policy.JobQueryPolicy;
import com.workflowplatform.core.job.policy.JobReadScopePolicy;
import com.workflowplatform.core.job.repository.JobProjectionRepository;
import com.workflowplatform.core.job.repository.specification.JobProjectionSpecification;
import com.workflowplatform.core.job.service.JobQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class JobQueryServiceImpl implements JobQueryService {

  private final JobProjectionRepository repo;
  private final JobQueryPolicy queryPolicy;
  private final JobReadScopePolicy scopePolicy;

  // ============================================================
  // 1. LIST
  // ============================================================

  @Override
  public JobPageResponse list(UUID environmentId, ListJobsRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request is required");
    Objects.requireNonNull(actor, "actor is required");

    queryPolicy.validate(
        request.rawPage(),
        request.rawPageSize(),
        request.rawSortBy(),
        request.rawSortDir(),
        request.statuses());

    scopePolicy.validateReadableScope(actor.isPlatformAdmin(), actor.teamScopeIds());

    PageRequest pageable =
        PageRequest.of(
            request.rawPage() - 1,
            request.rawPageSize(),
            buildSort(request.rawSortBy(), request.rawSortDir()));

    var spec = JobProjectionSpecification.fromRequest(environmentId, request);
    Page<JobProjectionEntity> page = repo.findAll(spec, pageable);

    List<JobListItemResponse> items =
        page.getContent().stream().map(JobMapper::toListItem).toList();

    return new JobPageResponse(
        items, page.getTotalElements(), request.rawPage(), request.rawPageSize());
  }

  /** Overload mới — nhận zeebeKey. */
  public JobDetailResponse getByZeebeKey(UUID environmentId, Long zeebeKey, ActorPrincipal actor) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(zeebeKey, "zeebeKey is required");
    Objects.requireNonNull(actor, "actor is required");

    scopePolicy.validateReadableScope(actor.isPlatformAdmin(), actor.teamScopeIds());

    return repo.findByZeebeKey(zeebeKey)
        .filter(entity -> environmentId.equals(entity.getEnvironmentId()))
        .map(JobMapper::toDetail)
        .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Job not found"));
  }

  /** Overload mới — nhận zeebeKeys. */
  public List<JobLookupResponse> lookupByZeebeKeys(
      UUID environmentId, Collection<Long> zeebeKeys, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(actor, "actor is required");

    scopePolicy.validateReadableScope(actor.isPlatformAdmin(), actor.teamScopeIds());

    if (zeebeKeys == null || zeebeKeys.isEmpty()) {
      return List.of();
    }

    return repo.findByEnvironmentIdAndZeebeKeyIn(environmentId, zeebeKeys).stream()
        .map(JobMapper::toLookup)
        .toList();
  }

  // ============================================================
  // PRIVATE — SORT
  // ============================================================

  private Sort buildSort(String sortBy, String sortDir) {
    String property = sortBy == null || sortBy.isBlank() ? "createdAt" : sortBy;
    Sort.Direction direction =
        "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    return Sort.by(direction, property);
  }
}
