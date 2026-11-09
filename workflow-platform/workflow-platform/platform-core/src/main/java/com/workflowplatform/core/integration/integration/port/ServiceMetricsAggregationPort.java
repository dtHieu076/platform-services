package com.workflowplatform.core.integration.integration.port;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Cross-module read port để Scheduled worker tổng hợp metrics theo service. */
public interface ServiceMetricsAggregationPort {

  List<ServiceMetricsAggregation> aggregateByService(Instant from, Instant to);

  ServiceMetricsAggregation aggregateForService(UUID serviceId, Instant from, Instant to);

  record ServiceMetricsAggregation(
      UUID serviceId,
      long totalJobs,
      long successCount,
      long failureCount,
      Integer p50Ms,
      Integer p95Ms,
      Integer p99Ms,
      Integer avgMs) {}
}
