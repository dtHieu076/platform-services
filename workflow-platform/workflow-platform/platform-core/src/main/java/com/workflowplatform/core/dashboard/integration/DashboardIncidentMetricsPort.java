package com.workflowplatform.core.dashboard.integration;

import java.util.UUID;

public interface DashboardIncidentMetricsPort {
  long countOpenIncidents(UUID environmentId);
}
