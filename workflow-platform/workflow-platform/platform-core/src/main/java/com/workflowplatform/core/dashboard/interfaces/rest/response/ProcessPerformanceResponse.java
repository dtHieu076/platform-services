package com.workflowplatform.core.dashboard.interfaces.rest.response;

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
}
