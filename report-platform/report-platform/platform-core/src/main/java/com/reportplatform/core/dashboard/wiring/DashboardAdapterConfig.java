package com.reportplatform.core.dashboard.wiring;

import com.reportplatform.core.dashboard.application.port.out.JobStatsPort;
import com.reportplatform.core.dashboard.application.port.out.TenantStatsPort;
import com.reportplatform.core.dashboard.infrastructure.stats.JobStatsAdapter;
import com.reportplatform.core.dashboard.infrastructure.stats.TenantStatsAdapter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class DashboardAdapterConfig {

    @Bean
    JobStatsPort jobStatsPort(JdbcTemplate jdbc) {
        return new JobStatsAdapter(jdbc);
    }

    @Bean
    TenantStatsPort tenantStatsPort(JdbcTemplate jdbc) {
        return new TenantStatsAdapter(jdbc);
    }
}
