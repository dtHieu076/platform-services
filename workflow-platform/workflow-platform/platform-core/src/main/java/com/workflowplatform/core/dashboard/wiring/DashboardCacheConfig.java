package com.workflowplatform.core.dashboard.wiring;

import com.workflowplatform.core.dashboard.application.port.out.DashboardQueryCachePort;
import com.workflowplatform.core.dashboard.infrastructure.cache.DashboardQueryCacheAdapter;
import com.workflowplatform.core.shared.application.port.out.CachePort;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DashboardCacheConfig {

    @Bean
    DashboardQueryCachePort dashboardQueryCachePort(CachePort cache) {
        return new DashboardQueryCacheAdapter(cache);
    }
}