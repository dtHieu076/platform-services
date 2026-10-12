package com.workflowplatform.core.job.service.impl;

import com.workflowplatform.core.job.dto.request.ListJobsRequest;
import com.workflowplatform.core.job.dto.response.JobDetailResponse;
import com.workflowplatform.core.job.dto.response.JobListItemResponse;
import com.workflowplatform.core.job.dto.response.JobLookupResponse;
import com.workflowplatform.core.job.dto.response.JobPageResponse;
import com.workflowplatform.core.job.entity.JobEntity;
import com.workflowplatform.core.job.mapper.JobMapper;
import com.workflowplatform.core.job.policy.JobQueryPolicy;
import com.workflowplatform.core.job.policy.JobReadScopePolicy;
import com.workflowplatform.core.job.repository.JobRepository;
import com.workflowplatform.core.job.repository.specification.JobSpecification;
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

  private final JobRepository repo;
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

    var spec = JobSpecification.fromRequest(environmentId, request);
    Page<JobEntity> page = repo.findAll(spec, pageable);

    List<JobListItemResponse> items =
        page.getContent().stream().map(JobMapper::toListItem).toList();

    return new JobPageResponse(
        items, page.getTotalElements(), request.rawPage(), request.rawPageSize());
  }

  // ============================================================
  // 2. GET BY ID
  // ============================================================

  @Override
  public JobDetailResponse getById(UUID environmentId, UUID jobId, ActorPrincipal actor) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(jobId, "jobId is required");
    Objects.requireNonNull(actor, "actor is required");

    scopePolicy.validateReadableScope(actor.isPlatformAdmin(), actor.teamScopeIds());

    return repo.findById(jobId)
        .filter(entity -> environmentId.equals(entity.getEnvironmentId()))
        .map(JobMapper::toDetail)
        .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "Job not found"));
  }

  // ============================================================
  // 3. LOOKUP
  // ============================================================

  @Override
  public List<JobLookupResponse> lookup(
      UUID environmentId, Collection<UUID> jobIds, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(actor, "actor is required");

    scopePolicy.validateReadableScope(actor.isPlatformAdmin(), actor.teamScopeIds());

    if (jobIds == null || jobIds.isEmpty()) {
      return List.of();
    }

    return repo.findByEnvironmentIdAndIdIn(environmentId, jobIds).stream()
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
