package com.workflowplatform.core.dashboard.wiring;

import com.workflowplatform.core.dashboard.application.mapper.DashboardOverviewViewMapper;
import com.workflowplatform.core.dashboard.application.mapper.ProcessPerformanceViewMapper;
import com.workflowplatform.core.dashboard.application.mapper.ServicePerformanceViewMapper;
import com.workflowplatform.core.dashboard.domain.policy.DashboardOverviewPolicy;
import com.workflowplatform.core.dashboard.domain.policy.ReportDateRangePolicy;
import com.workflowplatform.core.dashboard.domain.policy.ReportExportPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DashboardUseCaseConfig {
    @Bean DashboardOverviewViewMapper dashboardOverviewViewMapper() { return new DashboardOverviewViewMapper(); }
    @Bean ProcessPerformanceViewMapper processPerformanceViewMapper() { return new ProcessPerformanceViewMapper(); }
    @Bean ServicePerformanceViewMapper servicePerformanceViewMapper() { return new ServicePerformanceViewMapper(); }
    @Bean DashboardOverviewPolicy dashboardOverviewPolicy() { return new DashboardOverviewPolicy(); }
    @Bean ReportDateRangePolicy reportDateRangePolicy() { return new ReportDateRangePolicy(); }
    @Bean ReportExportPolicy reportExportPolicy() { return new ReportExportPolicy(); }
}
