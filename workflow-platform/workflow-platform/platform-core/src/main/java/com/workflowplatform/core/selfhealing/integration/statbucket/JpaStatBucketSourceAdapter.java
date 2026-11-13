package com.workflowplatform.core.selfhealing.integration.statbucket;

import com.workflowplatform.core.selfhealing.domain.platform.entity.StatBucketEntity;
import com.workflowplatform.core.selfhealing.repository.StatBucketRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaStatBucketSourceAdapter implements StatBucketSourcePort {

  private final StatBucketRepository repo;

  @Override
  public Optional<Baseline> findLatestBaseline(
      UUID processDefinitionId, String elementId, String jobType) {
    if (processDefinitionId == null || elementId == null || jobType == null) {
      return Optional.empty();
    }
    return repo.findTopByProcessDefinitionIdAndElementIdAndJobTypeOrderByBucketStartDesc(
            processDefinitionId, elementId, jobType)
        .map(this::toBaseline);
  }

  @Override
  public long countBuckets(UUID processDefinitionId, String elementId, String jobType) {
    if (processDefinitionId == null || elementId == null || jobType == null) return 0L;
    return repo.countByProcessDefinitionIdAndElementIdAndJobType(
        processDefinitionId, elementId, jobType);
  }

  private Baseline toBaseline(StatBucketEntity b) {
    return new Baseline(
        b.getTotalJobs(),
        b.getFailedJobs(),
        b.getP50Ms(),
        b.getP95Ms(),
        b.getP99Ms(),
        b.getAvgMs(),
        b.getBucketStart());
  }
}
