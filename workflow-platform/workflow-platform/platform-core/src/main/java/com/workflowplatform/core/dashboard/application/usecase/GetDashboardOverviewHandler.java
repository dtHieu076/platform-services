package com.workflowplatform.core.dashboard.application.usecase;

import com.workflowplatform.core.dashboard.application.mapper.DashboardOverviewViewMapper;
import com.workflowplatform.core.dashboard.application.port.in.GetDashboardOverviewUseCase;
import com.workflowplatform.core.dashboard.application.port.out.DashboardEnvironmentPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardIncidentMetricsPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardJobMetricsPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardProcessInstanceMetricsPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardServiceMetricsPort;
import com.workflowplatform.core.dashboard.application.query.GetDashboardOverviewQuery;
import com.workflowplatform.core.dashboard.application.view.DashboardOverviewView;
import com.workflowplatform.core.dashboard.domain.model.DashboardOverview;
import com.workflowplatform.core.dashboard.domain.policy.DashboardOverviewPolicy;
import com.workflowplatform.core.dashboard.domain.valueobject.DashboardMetricCount;
import com.workflowplatform.core.dashboard.domain.valueobject.JobThroughputPerMinute;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class GetDashboardOverviewHandler implements GetDashboardOverviewUseCase {

  private final DashboardEnvironmentPort environments;
  private final DashboardProcessInstanceMetricsPort processInstances;
  private final DashboardIncidentMetricsPort incidents;
  private final DashboardJobMetricsPort jobs;
  private final DashboardServiceMetricsPort services;
  private final DashboardOverviewPolicy policy;
  private final DashboardOverviewViewMapper mapper;

  @Override
  public DashboardOverviewView execute(GetDashboardOverviewQuery query) {
    GetDashboardOverviewQuery requiredQuery = Objects.requireNonNull(query, "query");
    UUID environmentId = environments.resolve(requiredQuery.environment());

    DashboardOverview overview =
        new DashboardOverview(
            DashboardMetricCount.of(processInstances.countRunningInstances(environmentId)),
            DashboardMetricCount.of(incidents.countOpenIncidents(environmentId)),
            JobThroughputPerMinute.of(jobs.jobThroughputPerMinute(environmentId)),
            processInstances.topFailingProcesses(environmentId),
            DashboardMetricCount.of(services.countOnlineServices(environmentId)),
            DashboardMetricCount.of(services.countOfflineServices(environmentId)));

    policy.validate(overview);
    return mapper.toView(overview);
  }
}
