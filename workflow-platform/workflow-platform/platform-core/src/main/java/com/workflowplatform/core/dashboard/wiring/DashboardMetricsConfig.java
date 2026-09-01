package com.workflowplatform.core.dashboard.wiring;

import com.workflowplatform.core.dashboard.application.port.out.DashboardIncidentMetricsPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardJobMetricsPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardProcessInstanceMetricsPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardServiceMetricsPort;
import com.workflowplatform.core.dashboard.infrastructure.metrics.JpaDashboardIncidentMetricsAdapter;
import com.workflowplatform.core.dashboard.infrastructure.metrics.JpaDashboardJobMetricsAdapter;
import com.workflowplatform.core.dashboard.infrastructure.metrics.JpaDashboardProcessInstanceMetricsAdapter;
import com.workflowplatform.core.dashboard.infrastructure.metrics.JpaDashboardServiceMetricsAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DashboardMetricsConfig {
    @Bean DashboardProcessInstanceMetricsPort dashboardProcessInstanceMetricsPort() { return new JpaDashboardProcessInstanceMetricsAdapter(); }
    @Bean DashboardIncidentMetricsPort dashboardIncidentMetricsPort() { return new JpaDashboardIncidentMetricsAdapter(); }
    @Bean DashboardJobMetricsPort dashboardJobMetricsPort() { return new JpaDashboardJobMetricsAdapter(); }
    @Bean DashboardServiceMetricsPort dashboardServiceMetricsPort() { return new JpaDashboardServiceMetricsAdapter(); }
}
