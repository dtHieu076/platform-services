package com.workflowplatform.core.dashboard.application.port.out;

import java.math.BigDecimal;
import java.util.UUID;

public interface DashboardJobMetricsPort {
    BigDecimal jobThroughputPerMinute(UUID environmentId);
}
