package com.workflowplatform.core.dashboard.application.port.out;

import java.util.UUID;

public interface DashboardIncidentMetricsPort {
    long countOpenIncidents(UUID environmentId);
}
