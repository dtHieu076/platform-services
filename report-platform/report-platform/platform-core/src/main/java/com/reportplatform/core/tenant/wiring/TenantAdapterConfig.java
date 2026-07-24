package com.reportplatform.core.tenant.wiring;

import com.reportplatform.core.tenant.application.port.out.TenantEventPublisher;
import com.reportplatform.core.tenant.application.port.out.TenantReadModel;
import com.reportplatform.core.tenant.application.port.out.TenantRepository;
import com.reportplatform.core.tenant.infrastructure.messaging.TenantEventPublisherAdapter;
import com.reportplatform.core.tenant.infrastructure.persistence.repository.TenantRepositoryAdapter;
import com.reportplatform.core.tenant.infrastructure.persistence.repository.TenantSpringDataRepository;
import com.reportplatform.core.tenant.infrastructure.readmodel.TenantReadModelAdapter;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * §10 — Wiring các driven adapter (impl port/out).
 * §7.5 — CHỈ chứa @Bean factory, không có logic.
 */
@Configuration
class TenantAdapterConfig {

    @Bean
    TenantRepository tenantRepository(TenantSpringDataRepository springData) {
        return new TenantRepositoryAdapter(springData);
    }

    @Bean
    TenantReadModel tenantReadModel(JdbcTemplate jdbcTemplate) {
        return new TenantReadModelAdapter(jdbcTemplate);
    }

    @Bean
    TenantEventPublisher tenantEventPublisher(ApplicationEventPublisher springPublisher) {
        return new TenantEventPublisherAdapter(springPublisher);
    }
}
