package com.reportplatform.core.platformconfig.wiring;

import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigCache;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigEventPublisher;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigReadModel;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigRepository;
import com.reportplatform.core.platformconfig.infrastructure.cache.InMemoryPlatformConfigCacheAdapter;
import com.reportplatform.core.platformconfig.infrastructure.messaging.PlatformConfigEventPublisherAdapter;
import com.reportplatform.core.platformconfig.infrastructure.persistence.repository.PlatformConfigRepositoryAdapter;
import com.reportplatform.core.platformconfig.infrastructure.persistence.repository.PlatformConfigSpringDataRepository;
import com.reportplatform.core.platformconfig.infrastructure.readmodel.PlatformConfigReadModelAdapter;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class PlatformConfigAdapterConfig {

    @Bean
    PlatformConfigRepository platformConfigRepository(PlatformConfigSpringDataRepository sd) {
        return new PlatformConfigRepositoryAdapter(sd);
    }

    @Bean
    PlatformConfigReadModel platformConfigReadModel(JdbcTemplate jdbc) {
        return new PlatformConfigReadModelAdapter(jdbc);
    }

    @Bean
    PlatformConfigCache platformConfigCache() {
        return new InMemoryPlatformConfigCacheAdapter();
    }

    @Bean
    PlatformConfigEventPublisher platformConfigEventPublisher(ApplicationEventPublisher pub) {
        return new PlatformConfigEventPublisherAdapter(pub);
    }
}
