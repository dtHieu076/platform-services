package com.workflowplatform.core.dashboard.application.usecase;

import com.workflowplatform.core.dashboard.application.port.in.GetProcessPerformanceReportUseCase;
import com.workflowplatform.core.dashboard.application.port.out.DashboardEnvironmentPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardProcessInstanceMetricsPort;
import com.workflowplatform.core.dashboard.application.query.GetProcessPerformanceReportQuery;
import com.workflowplatform.core.dashboard.application.view.ProcessPerformanceView;
import com.workflowplatform.core.dashboard.domain.policy.ReportDateRangePolicy;
import com.workflowplatform.core.dashboard.domain.valueobject.ReportDateRange;
import java.util.List;

public final class GetProcessPerformanceReportHandler implements GetProcessPerformanceReportUseCase {
    private final DashboardEnvironmentPort environments;
    private final DashboardProcessInstanceMetricsPort metrics;
    private final ReportDateRangePolicy dateRangePolicy;

    public GetProcessPerformanceReportHandler(DashboardEnvironmentPort environments, DashboardProcessInstanceMetricsPort metrics, ReportDateRangePolicy dateRangePolicy) {
        this.environments = environments;
        this.metrics = metrics;
        this.dateRangePolicy = dateRangePolicy;
    }

    @Override
    public List<ProcessPerformanceView> execute(GetProcessPerformanceReportQuery query) {
        dateRangePolicy.validate(ReportDateRange.of(query.from(), query.to()));
        var environmentId = environments.resolve(query.environment());
        return metrics.processPerformance(environmentId, query.processDefinitionId(), query.from(), query.to());
    }
}
