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

/** Core Dashboard overview use case; reads source metrics without knowing output may be cached by an outer decorator. */
public final class GetDashboardOverviewHandler implements GetDashboardOverviewUseCase {

    private final DashboardEnvironmentPort environments;
    private final DashboardProcessInstanceMetricsPort processInstances;
    private final DashboardIncidentMetricsPort incidents;
    private final DashboardJobMetricsPort jobs;
    private final DashboardServiceMetricsPort services;
    private final DashboardOverviewPolicy policy;
    private final DashboardOverviewViewMapper mapper;

    public GetDashboardOverviewHandler(
            DashboardEnvironmentPort environments,
            DashboardProcessInstanceMetricsPort processInstances,
            DashboardIncidentMetricsPort incidents,
            DashboardJobMetricsPort jobs,
            DashboardServiceMetricsPort services,
            DashboardOverviewPolicy policy,
            DashboardOverviewViewMapper mapper
    ) {
        this.environments = Objects.requireNonNull(environments, "environments");
        this.processInstances = Objects.requireNonNull(processInstances, "processInstances");
        this.incidents = Objects.requireNonNull(incidents, "incidents");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.services = Objects.requireNonNull(services, "services");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public DashboardOverviewView execute(GetDashboardOverviewQuery query) {
        GetDashboardOverviewQuery requiredQuery = Objects.requireNonNull(query, "query");
        UUID environmentId = environments.resolve(requiredQuery.environment());

        DashboardOverview overview = new DashboardOverview(
                DashboardMetricCount.of(processInstances.countRunningInstances(environmentId)),
                DashboardMetricCount.of(incidents.countOpenIncidents(environmentId)),
                JobThroughputPerMinute.of(jobs.jobThroughputPerMinute(environmentId)),
                processInstances.topFailingProcesses(environmentId),
                DashboardMetricCount.of(services.countOnlineServices(environmentId)),
                DashboardMetricCount.of(services.countOfflineServices(environmentId))
        );

        policy.validate(overview);
        return mapper.toView(overview);
    }
}