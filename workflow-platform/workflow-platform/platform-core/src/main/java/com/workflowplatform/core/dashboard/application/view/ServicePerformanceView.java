package com.workflowplatform.core.dashboard.application.view;

import java.math.BigDecimal;
import java.util.UUID;

public record ServicePerformanceView(UUID serviceId, String serviceName, BigDecimal throughput, BigDecimal errorRate, BigDecimal avgResponseTimeMs) {
}
