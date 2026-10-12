package com.workflowplatform.core.dashboard.integration;

import com.workflowplatform.core.dashboard.dto.response.ServicePerformanceResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface DashboardServiceMetricsPort {

  long countOnlineServices(UUID environmentId);

  long countOfflineServices(UUID environmentId);

  List<ServicePerformanceResponse> servicePerformance(UUID environmentId, Instant from, Instant to);
}
