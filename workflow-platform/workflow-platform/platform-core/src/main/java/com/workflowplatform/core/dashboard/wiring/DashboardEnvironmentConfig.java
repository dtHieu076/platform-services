package com.workflowplatform.core.dashboard.wiring;

import com.workflowplatform.core.dashboard.application.port.out.DashboardEnvironmentPort;
import com.workflowplatform.core.dashboard.infrastructure.environment.SystemConfigDashboardEnvironmentAdapter;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DashboardEnvironmentConfig {
    @Bean DashboardEnvironmentPort dashboardEnvironmentPort(EnvironmentResolver resolver) { return new SystemConfigDashboardEnvironmentAdapter(resolver); }
}
