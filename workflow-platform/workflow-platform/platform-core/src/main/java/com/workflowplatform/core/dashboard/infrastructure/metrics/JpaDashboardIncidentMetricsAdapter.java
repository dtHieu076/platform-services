package com.workflowplatform.core.dashboard.infrastructure.metrics;

import com.workflowplatform.core.dashboard.application.port.out.DashboardIncidentMetricsPort;
import java.util.UUID;

public final class JpaDashboardIncidentMetricsAdapter implements DashboardIncidentMetricsPort {
    @Override
    public long countOpenIncidents(UUID environmentId) {
        return 0L;
    }
}
