package com.workflowplatform.core.dashboard.infrastructure.metrics;

import com.workflowplatform.core.dashboard.application.port.out.DashboardProcessInstanceMetricsPort;
import com.workflowplatform.core.dashboard.application.view.ProcessPerformanceView;
import com.workflowplatform.core.dashboard.application.view.TopFailingProcessView;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Adapter boundary for process-instance metrics.
 *
 * This implementation is intentionally conservative: repository-specific
 * method signatures are kept outside application/domain and must be connected
 * here according to the real processinstance port/repository available in the
 * target codebase.
 */
public final class JpaDashboardProcessInstanceMetricsAdapter implements DashboardProcessInstanceMetricsPort {
    @Override
    public long countRunningInstances(UUID environmentId) {
        return 0L;
    }

    @Override
    public List<TopFailingProcessView> topFailingProcesses(UUID environmentId) {
        return List.of();
    }

    @Override
    public List<ProcessPerformanceView> processPerformance(UUID environmentId, UUID processDefinitionId, Instant from, Instant to) {
        return List.of();
    }
}
