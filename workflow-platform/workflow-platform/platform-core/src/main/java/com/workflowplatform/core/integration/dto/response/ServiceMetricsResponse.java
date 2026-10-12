package com.workflowplatform.core.integration.dto.response;

import com.workflowplatform.core.integration.entity.ServiceMetricsDailyEntity;
import java.time.LocalDate;

public record ServiceMetricsResponse(
    LocalDate date,
    long totalJobs,
    long successCount,
    long failureCount,
    double successRate,
    Integer p50Ms,
    Integer p95Ms,
    Integer p99Ms,
    Integer avgMs) {

  public static ServiceMetricsResponse fromEntity(ServiceMetricsDailyEntity e) {
    long total = e.getTotalJobs();
    double rate = total == 0L ? 0.0 : (double) e.getSuccessCount() / total;
    return new ServiceMetricsResponse(
        e.getMetricDate(),
        total,
        e.getSuccessCount(),
        e.getFailureCount(),
        rate,
        e.getP50Ms(),
        e.getP95Ms(),
        e.getP99Ms(),
        e.getAvgMs());
  }
}
