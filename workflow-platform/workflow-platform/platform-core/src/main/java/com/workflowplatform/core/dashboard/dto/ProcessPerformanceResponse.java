package com.workflowplatform.core.dashboard.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessPerformanceResponse {
    private UUID processDefinitionId;
    private String processName;
    private BigDecimal avgDurationMs;
    private BigDecimal medianDurationMs;
    private BigDecimal successRate;
    private Long successCount;
    private Long failureCount;
    private Long totalCount;
    private List<TrendPoint> trend;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrendPoint {
        private String period;
        private Integer completedCount;
        private Integer failedCount;
    }
}