package com.workflowplatform.core.dashboard.wiring;

import com.workflowplatform.core.dashboard.application.mapper.DashboardOverviewViewMapper;
import com.workflowplatform.core.dashboard.application.port.in.ExportReportUseCase;
import com.workflowplatform.core.dashboard.application.port.in.GetDashboardOverviewUseCase;
import com.workflowplatform.core.dashboard.application.port.in.GetProcessPerformanceReportUseCase;
import com.workflowplatform.core.dashboard.application.port.in.GetServicePerformanceReportUseCase;
import com.workflowplatform.core.dashboard.application.port.out.CurrentReportActorPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardEnvironmentPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardIncidentMetricsPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardJobMetricsPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardProcessInstanceMetricsPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardQueryCachePort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardReportExportPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardServiceMetricsPort;
import com.workflowplatform.core.dashboard.application.usecase.CachedGetDashboardOverviewUseCase;
import com.workflowplatform.core.dashboard.application.usecase.ExportReportHandler;
import com.workflowplatform.core.dashboard.application.usecase.GetDashboardOverviewHandler;
import com.workflowplatform.core.dashboard.application.usecase.GetProcessPerformanceReportHandler;
import com.workflowplatform.core.dashboard.application.usecase.GetServicePerformanceReportHandler;
import com.workflowplatform.core.dashboard.domain.policy.DashboardOverviewPolicy;
import com.workflowplatform.core.dashboard.domain.policy.ReportDateRangePolicy;
import com.workflowplatform.core.dashboard.domain.policy.ReportExportPolicy;
import com.workflowplatform.core.dashboard.infrastructure.transaction.TransactionalExportReportUseCase;
import com.workflowplatform.core.dashboard.infrastructure.transaction.TransactionalGetDashboardOverviewUseCase;
import com.workflowplatform.core.dashboard.infrastructure.transaction.TransactionalGetProcessPerformanceReportUseCase;
import com.workflowplatform.core.dashboard.infrastructure.transaction.TransactionalGetServicePerformanceReportUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DashboardTransactionConfig {

    @Bean
    GetDashboardOverviewUseCase getDashboardOverviewUseCase(
            DashboardEnvironmentPort environments,
            DashboardQueryCachePort cache,
            DashboardProcessInstanceMetricsPort processInstances,
            DashboardIncidentMetricsPort incidents,
            DashboardJobMetricsPort jobs,
            DashboardServiceMetricsPort services,
            DashboardOverviewPolicy policy,
            DashboardOverviewViewMapper mapper
    ) {
        GetDashboardOverviewUseCase core = new GetDashboardOverviewHandler(
                environments, processInstances, incidents, jobs, services, policy, mapper
        );
        GetDashboardOverviewUseCase transactional = new TransactionalGetDashboardOverviewUseCase(core);
        return new CachedGetDashboardOverviewUseCase(transactional, environments, cache);
    }

    @Bean
    GetProcessPerformanceReportUseCase getProcessPerformanceReportUseCase(
            DashboardEnvironmentPort environments,
            DashboardProcessInstanceMetricsPort metrics,
            ReportDateRangePolicy dateRangePolicy
    ) {
        return new TransactionalGetProcessPerformanceReportUseCase(
                new GetProcessPerformanceReportHandler(environments, metrics, dateRangePolicy)
        );
    }

    @Bean
    GetServicePerformanceReportUseCase getServicePerformanceReportUseCase(
            DashboardEnvironmentPort environments,
            DashboardServiceMetricsPort metrics,
            ReportDateRangePolicy dateRangePolicy
    ) {
        return new TransactionalGetServicePerformanceReportUseCase(
                new GetServicePerformanceReportHandler(environments, metrics, dateRangePolicy)
        );
    }

    @Bean
    ExportReportUseCase exportReportUseCase(
            DashboardEnvironmentPort environments,
            CurrentReportActorPort currentActor,
            DashboardReportExportPort exporter,
            ReportDateRangePolicy dateRangePolicy,
            ReportExportPolicy exportPolicy
    ) {
        return new TransactionalExportReportUseCase(
                new ExportReportHandler(environments, currentActor, exporter, dateRangePolicy, exportPolicy)
        );
    }
}