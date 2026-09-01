package com.workflowplatform.core.dashboard.application.port.out;

import com.workflowplatform.core.dashboard.application.view.ServicePerformanceView;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface DashboardServiceMetricsPort {
    long countOnlineServices(UUID environmentId);
    long countOfflineServices(UUID environmentId);
    List<ServicePerformanceView> servicePerformance(UUID environmentId, Instant from, Instant to);
}
