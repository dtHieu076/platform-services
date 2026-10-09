package com.workflowplatform.core.job.infrastructure.persistence.adapter;

import com.workflowplatform.core.job.application.port.out.JobQueryPort;
import com.workflowplatform.core.job.application.query.GetJobByIdQuery;
import com.workflowplatform.core.job.application.query.ListJobsQuery;
import com.workflowplatform.core.job.application.query.LookupJobsQuery;
import com.workflowplatform.core.job.application.view.JobDetailView;
import com.workflowplatform.core.job.application.view.JobLookupView;
import com.workflowplatform.core.job.application.view.JobPageView;
import com.workflowplatform.core.job.infrastructure.persistence.mapper.JobJpaMapper;
import com.workflowplatform.core.job.infrastructure.persistence.repository.JobSpringDataRepository;
import com.workflowplatform.core.job.infrastructure.persistence.specification.JobJpaSpecification;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaJobQueryAdapter implements JobQueryPort {
  private final JobSpringDataRepository repository;
  private final JobJpaMapper mapper;

  @Override
  public JobPageView list(
      UUID environmentId, ListJobsQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds) {
    var pageRequest =
        PageRequest.of(query.page() - 1, query.pageSize(), sort(query.sortBy(), query.sortDir()));
    var page =
        repository.findAll(
            JobJpaSpecification.list(environmentId, query, platformAdmin, scopedTeamIds),
            pageRequest);
    return new JobPageView(
        page.getContent().stream().map(mapper::toListItem).toList(),
        page.getTotalElements(),
        query.page(),
        query.pageSize());
  }

  @Override
  public Optional<JobDetailView> getById(
      UUID environmentId, GetJobByIdQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds) {
    return repository
        .findById(query.jobId())
        .filter(entity -> environmentId.equals(entity.getEnvironmentId()))
        .map(mapper::toDetail);
  }

  @Override
  public List<JobLookupView> lookup(
      UUID environmentId, LookupJobsQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds) {
    if (query.jobIds() == null || query.jobIds().isEmpty()) {
      return List.of();
    }
    return repository.findByEnvironmentIdAndIdIn(environmentId, query.jobIds()).stream()
        .map(mapper::toLookup)
        .toList();
  }

  private Sort sort(String sortBy, String sortDir) {
    var property = sortBy == null || sortBy.isBlank() ? "createdAt" : sortBy;
    var direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    return Sort.by(direction, property);
  }
}
