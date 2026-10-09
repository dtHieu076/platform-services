package com.workflowplatform.core.dashboard.infrastructure.metrics;

import com.workflowplatform.core.dashboard.application.port.out.DashboardProcessInstanceMetricsPort;
import com.workflowplatform.core.dashboard.application.view.ProcessPerformanceView;
import com.workflowplatform.core.dashboard.application.view.TopFailingProcessView;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class JpaDashboardProcessInstanceMetricsAdapter
    implements DashboardProcessInstanceMetricsPort {

  @Override
  public long countRunningInstances(UUID environmentId) {
    return 0L;
  }

  @Override
  public List<TopFailingProcessView> topFailingProcesses(UUID environmentId) {
    return List.of();
  }

  @Override
  public List<ProcessPerformanceView> processPerformance(
      UUID environmentId, UUID processDefinitionId, Instant from, Instant to) {
    return List.of();
  }
}
