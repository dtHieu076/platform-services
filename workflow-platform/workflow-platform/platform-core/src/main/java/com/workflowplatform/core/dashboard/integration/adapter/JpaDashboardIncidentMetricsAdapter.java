package com.workflowplatform.core.dashboard.integration.adapter;

import com.workflowplatform.core.dashboard.integration.DashboardIncidentMetricsPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaDashboardIncidentMetricsAdapter implements DashboardIncidentMetricsPort {

  @Override
  public long countOpenIncidents(UUID environmentId) {
    // Code cũ giữ nguyên — placeholder trả 0
    return 0L;
  }
}
