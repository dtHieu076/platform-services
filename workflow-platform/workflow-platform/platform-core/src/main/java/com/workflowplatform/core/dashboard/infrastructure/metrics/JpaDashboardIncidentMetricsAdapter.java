package com.workflowplatform.core.dashboard.infrastructure.metrics;

import com.workflowplatform.core.dashboard.application.port.out.DashboardIncidentMetricsPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class JpaDashboardIncidentMetricsAdapter implements DashboardIncidentMetricsPort {
  @Override
  public long countOpenIncidents(UUID environmentId) {
    return 0L;
  }
}
