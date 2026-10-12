package com.workflowplatform.core.dashboard.service.impl;

import com.workflowplatform.core.dashboard.dto.response.DashboardOverviewResponse;
import com.workflowplatform.core.dashboard.integration.DashboardIncidentMetricsPort;
import com.workflowplatform.core.dashboard.integration.DashboardJobMetricsPort;
import com.workflowplatform.core.dashboard.integration.DashboardProcessInstanceMetricsPort;
import com.workflowplatform.core.dashboard.integration.DashboardServiceMetricsPort;
import com.workflowplatform.core.dashboard.mapper.DashboardMapper;
import com.workflowplatform.core.dashboard.service.DashboardQueryService;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardQueryServiceImpl implements DashboardQueryService {

  private final DashboardProcessInstanceMetricsPort processInstances;
  private final DashboardIncidentMetricsPort incidents;
  private final DashboardJobMetricsPort jobs;
  private final DashboardServiceMetricsPort services;

  @Override
  public DashboardOverviewResponse overview(UUID environmentId) {
    Objects.requireNonNull(environmentId, "environmentId is required");

    return DashboardMapper.toOverview(
        processInstances.countRunningInstances(environmentId),
        incidents.countOpenIncidents(environmentId),
        jobs.jobThroughputPerMinute(environmentId),
        processInstances.topFailingProcesses(environmentId),
        services.countOnlineServices(environmentId),
        services.countOfflineServices(environmentId));
  }
}
