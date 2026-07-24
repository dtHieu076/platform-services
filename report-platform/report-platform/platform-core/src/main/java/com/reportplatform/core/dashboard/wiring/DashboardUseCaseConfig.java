package com.reportplatform.core.dashboard.wiring;

import com.reportplatform.core.dashboard.application.port.in.GetDashboardSummaryUseCase;
import com.reportplatform.core.dashboard.application.port.out.JobStatsPort;
import com.reportplatform.core.dashboard.application.port.out.TenantStatsPort;
import com.reportplatform.core.dashboard.application.usecase.GetDashboardSummaryUseCaseImpl;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Read-only use case → KHÔNG cần transaction decorator.
 */
@Configuration
class DashboardUseCaseConfig {

    @Bean
    GetDashboardSummaryUseCase getDashboardSummaryUseCase(JobStatsPort jobStatsPort,
                                                          TenantStatsPort tenantStatsPort) {
        return new GetDashboardSummaryUseCaseImpl(jobStatsPort, tenantStatsPort);
    }
}
