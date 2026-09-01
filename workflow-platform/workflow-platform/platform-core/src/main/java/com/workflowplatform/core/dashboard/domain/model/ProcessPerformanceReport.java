package com.workflowplatform.core.dashboard.domain.model;

import com.workflowplatform.core.dashboard.application.view.ReportTrendPointView;
import com.workflowplatform.core.dashboard.domain.valueobject.DurationMillis;
import com.workflowplatform.core.dashboard.domain.valueobject.FailureCount;
import com.workflowplatform.core.dashboard.domain.valueobject.SuccessCount;
import com.workflowplatform.core.dashboard.domain.valueobject.SuccessRate;
import java.util.List;
import java.util.UUID;

public record ProcessPerformanceReport(
    UUID processDefinitionId,
    String processName,
    DurationMillis avgDurationMs,
    DurationMillis medianDurationMs,
    SuccessRate successRate,
    SuccessCount successCount,
    FailureCount failureCount,
    Long totalCount,
    List<ReportTrendPointView> trend) {

    public ProcessPerformanceReport {
        trend = trend == null ? List.of() : List.copyOf(trend);
        totalCount = totalCount == null ? 0L : totalCount;
        if (totalCount < 0) {
            throw new IllegalArgumentException("TOTAL_COUNT_NEGATIVE");
        }
    }
}
