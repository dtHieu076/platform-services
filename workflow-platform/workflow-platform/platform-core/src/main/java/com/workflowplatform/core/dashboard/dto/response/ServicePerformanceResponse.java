package com.workflowplatform.core.dashboard.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record ServicePerformanceResponse(
    UUID serviceId,
    String serviceName,
    BigDecimal throughput,
    BigDecimal errorRate,
    BigDecimal avgResponseTimeMs) {}
