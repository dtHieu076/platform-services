package com.workflowplatform.core.dashboard.wiring;

import com.workflowplatform.core.dashboard.application.port.out.DashboardReportExportPort;
import com.workflowplatform.core.dashboard.infrastructure.reporting.DashboardReportExportAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DashboardReportingConfig {
    @Bean DashboardReportExportPort dashboardReportExportPort() { return new DashboardReportExportAdapter(); }
}
