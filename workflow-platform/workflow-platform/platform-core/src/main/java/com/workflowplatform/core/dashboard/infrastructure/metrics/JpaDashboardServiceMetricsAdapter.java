package com.workflowplatform.core.dashboard.infrastructure.metrics;

import com.workflowplatform.core.dashboard.application.port.out.DashboardServiceMetricsPort;
import com.workflowplatform.core.dashboard.application.view.ServicePerformanceView;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class JpaDashboardServiceMetricsAdapter implements DashboardServiceMetricsPort {

  @Override
  public long countOnlineServices(UUID environmentId) {
    return 0L;
  }

  @Override
  public long countOfflineServices(UUID environmentId) {
    return 0L;
  }

  @Override
  public List<ServicePerformanceView> servicePerformance(
      UUID environmentId, Instant from, Instant to) {
    return List.of();
  }
}
