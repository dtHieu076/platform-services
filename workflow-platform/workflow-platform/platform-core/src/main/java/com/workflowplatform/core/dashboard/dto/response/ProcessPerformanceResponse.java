package com.workflowplatform.core.dashboard.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ProcessPerformanceResponse(
    UUID processDefinitionId,
    String processName,
    BigDecimal avgDurationMs,
    BigDecimal medianDurationMs,
    BigDecimal successRate,
    Long successCount,
    Long failureCount,
    Long totalCount,
    List<ReportTrendPointResponse> trend) {

  public ProcessPerformanceResponse {
    trend = trend == null ? List.of() : List.copyOf(trend);
  }
}
