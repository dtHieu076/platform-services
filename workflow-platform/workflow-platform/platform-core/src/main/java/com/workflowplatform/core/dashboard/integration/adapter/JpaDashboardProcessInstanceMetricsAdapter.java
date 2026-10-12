package com.workflowplatform.core.dashboard.integration.adapter;

import com.workflowplatform.core.dashboard.dto.response.ProcessPerformanceResponse;
import com.workflowplatform.core.dashboard.dto.response.TopFailingProcessResponse;
import com.workflowplatform.core.dashboard.integration.DashboardProcessInstanceMetricsPort;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaDashboardProcessInstanceMetricsAdapter
    implements DashboardProcessInstanceMetricsPort {

  @Override
  public long countRunningInstances(UUID environmentId) {
    // Code cũ giữ nguyên — placeholder
    return 0L;
  }

  @Override
  public List<TopFailingProcessResponse> topFailingProcesses(UUID environmentId) {
    // Code cũ giữ nguyên — placeholder
    return List.of();
  }

  @Override
  public List<ProcessPerformanceResponse> processPerformance(
      UUID environmentId, UUID processDefinitionId, Instant from, Instant to) {
    // Code cũ giữ nguyên — placeholder
    return List.of();
  }
}
