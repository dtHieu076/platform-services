package com.workflowplatform.core.dashboard.infrastructure.metrics;

import com.workflowplatform.core.dashboard.application.port.out.DashboardJobMetricsPort;
import java.math.BigDecimal;
import java.util.UUID;

public final class JpaDashboardJobMetricsAdapter implements DashboardJobMetricsPort {
    @Override
    public BigDecimal jobThroughputPerMinute(UUID environmentId) {
        return BigDecimal.ZERO;
    }
}
