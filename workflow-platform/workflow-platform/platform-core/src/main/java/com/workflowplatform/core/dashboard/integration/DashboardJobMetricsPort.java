package com.workflowplatform.core.dashboard.integration;

import java.math.BigDecimal;
import java.util.UUID;

public interface DashboardJobMetricsPort {
  BigDecimal jobThroughputPerMinute(UUID environmentId);
}
