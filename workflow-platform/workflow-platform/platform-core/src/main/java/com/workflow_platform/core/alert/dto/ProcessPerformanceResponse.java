package com.workflow_platform.core.alert.dto;

import lombok.*;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessPerformanceResponse {
    private String period;
    private BigDecimal avgDurationMs;
    private BigDecimal medianDurationMs;
    private long successCount;
    private long failureCount;
    private BigDecimal successRate;
}