package com.workflowplatform.core.selfhealing.integration.statbucket;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface StatBucketSourcePort {

  Optional<Baseline> findLatestBaseline(UUID processDefinitionId, String elementId, String jobType);

  long countBuckets(UUID processDefinitionId, String elementId, String jobType);

  record Baseline(
      long totalJobs,
      long failedJobs,
      Integer p50Ms,
      Integer p95Ms,
      Integer p99Ms,
      Integer avgMs,
      Instant bucketStart) {}
}
