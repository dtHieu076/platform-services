package com.workflowplatform.core.integration.dto.response;

import java.util.List;

/**
 * Tổng hợp số liệu cho toàn bộ range — phục vụ KPI cards trên dashboard. Sparkline arrays cho phép
 * FE render mini-chart mà không cần đọc lại items.
 */
public record ServiceMetricsSummary(
    long totalJobs,
    long successCount,
    long failureCount,
    double avgSuccessRate,
    Integer avgP50Ms,
    Integer avgP95Ms,
    Integer avgP99Ms,
    Integer avgMs,
    List<Long> sparklineTotalJobs,
    List<Double> sparklineSuccessRate) {

  public ServiceMetricsSummary {
    sparklineTotalJobs = sparklineTotalJobs == null ? List.of() : List.copyOf(sparklineTotalJobs);
    sparklineSuccessRate =
        sparklineSuccessRate == null ? List.of() : List.copyOf(sparklineSuccessRate);
  }

  public static ServiceMetricsSummary empty() {
    return new ServiceMetricsSummary(0L, 0L, 0L, 0.0, null, null, null, null, List.of(), List.of());
  }
}
