package com.workflowplatform.core.dashboard.application.port.out;

import com.workflowplatform.core.dashboard.application.view.ProcessPerformanceView;
import com.workflowplatform.core.dashboard.application.view.TopFailingProcessView;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface DashboardProcessInstanceMetricsPort {
    long countRunningInstances(UUID environmentId);
    List<TopFailingProcessView> topFailingProcesses(UUID environmentId);
    List<ProcessPerformanceView> processPerformance(UUID environmentId, UUID processDefinitionId, Instant from, Instant to);
}
