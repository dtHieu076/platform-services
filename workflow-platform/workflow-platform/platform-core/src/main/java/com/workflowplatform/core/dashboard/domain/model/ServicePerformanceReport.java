package com.workflowplatform.core.dashboard.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public record ServicePerformanceReport(UUID serviceId, String serviceName, BigDecimal throughput, BigDecimal errorRate, BigDecimal avgResponseTimeMs) {
}
