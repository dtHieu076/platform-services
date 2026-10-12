package com.workflowplatform.core.job.integration.adapter;

import com.workflowplatform.core.integration.integration.ServiceJobLookupPort;
import com.workflowplatform.core.job.entity.JobEntity;
import com.workflowplatform.core.job.repository.JobRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ServiceJobLookupAdapter implements ServiceJobLookupPort {

  private static final String STATUS_LOCKED = "locked";
  private static final String STATUS_FAILED = "failed";

  private final JobRepository jobs;

  @Override
  public long countInFlightJobs(UUID serviceId) {
    if (serviceId == null) return 0L;
    return jobs.countByLockedByServiceIdAndStatus(serviceId, STATUS_LOCKED);
  }

  @Override
  public long countFailedJobsSince(UUID serviceId, Instant since) {
    if (serviceId == null || since == null) return 0L;
    return jobs.countByLockedByServiceIdAndStatusAndCompletedAtAfter(
        serviceId, STATUS_FAILED, since);
  }

  @Override
  public List<RecentFailureItem> findRecentFailures(UUID serviceId, Instant since, int limit) {
    if (serviceId == null || since == null || limit <= 0) return List.of();

    return jobs
        .findByLockedByServiceIdAndStatusAndCompletedAtAfterOrderByCompletedAtDesc(
            serviceId, STATUS_FAILED, since, PageRequest.of(0, limit))
        .stream()
        .map(this::toItem)
        .toList();
  }

  private RecentFailureItem toItem(JobEntity j) {
    return new RecentFailureItem(
        j.getId(),
        j.getZeebeJobKey(),
        j.getTopicName(),
        j.getProcessInstanceId(),
        j.effectiveElementId(),
        j.getElementName(),
        j.getErrorMessage(),
        j.getCompletedAt());
  }
}
