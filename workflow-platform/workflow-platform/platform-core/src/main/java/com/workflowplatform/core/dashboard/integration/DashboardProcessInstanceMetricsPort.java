package com.workflowplatform.core.dashboard.integration;

import com.workflowplatform.core.dashboard.dto.response.ProcessPerformanceResponse;
import com.workflowplatform.core.dashboard.dto.response.TopFailingProcessResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface DashboardProcessInstanceMetricsPort {

  long countRunningInstances(UUID environmentId);

  List<TopFailingProcessResponse> topFailingProcesses(UUID environmentId);

  List<ProcessPerformanceResponse> processPerformance(
      UUID environmentId, UUID processDefinitionId, Instant from, Instant to);
}
