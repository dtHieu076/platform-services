package com.workflowplatform.core.dashboard.wiring;

import com.workflowplatform.core.dashboard.interfaces.rest.mapper.DashboardRestMapper;
import com.workflowplatform.core.dashboard.interfaces.rest.mapper.ReportRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DashboardRestConfig {
    @Bean DashboardRestMapper dashboardRestMapper() { return new DashboardRestMapper(); }
    @Bean ReportRestMapper reportRestMapper() { return new ReportRestMapper(); }
}
