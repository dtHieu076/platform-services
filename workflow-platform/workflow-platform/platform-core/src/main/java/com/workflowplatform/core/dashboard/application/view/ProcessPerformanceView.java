package com.workflowplatform.core.dashboard.application.view;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ProcessPerformanceView(
    UUID processDefinitionId,
    String processName,
    BigDecimal avgDurationMs,
    BigDecimal medianDurationMs,
    BigDecimal successRate,
    Long successCount,
    Long failureCount,
    Long totalCount,
    List<ReportTrendPointView> trend) {

    public ProcessPerformanceView {
        trend = trend == null ? List.of() : List.copyOf(trend);
    }
}
