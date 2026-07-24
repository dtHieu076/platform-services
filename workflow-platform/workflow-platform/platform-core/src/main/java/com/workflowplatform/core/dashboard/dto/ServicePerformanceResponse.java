package com.workflowplatform.core.dashboard.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServicePerformanceResponse {
    private UUID serviceId;
    private String serviceName;
    private BigDecimal throughput;
    private BigDecimal errorRate;
    private BigDecimal avgResponseTimeMs;
}
