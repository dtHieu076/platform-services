package com.reportplatform.core.provider.wiring;

import com.reportplatform.core.platform.security.crypto.HashService;
import com.reportplatform.core.provider.application.port.out.ApiKeyGenerator;
import com.reportplatform.core.provider.application.port.out.ApiKeyHasher;
import com.reportplatform.core.provider.application.port.out.ProviderEventPublisher;
import com.reportplatform.core.provider.application.port.out.ProviderReadModel;
import com.reportplatform.core.provider.application.port.out.ProviderRepository;
import com.reportplatform.core.provider.infrastructure.messaging.ProviderEventPublisherAdapter;
import com.reportplatform.core.provider.infrastructure.persistence.repository.ProviderRepositoryAdapter;
import com.reportplatform.core.provider.infrastructure.persistence.repository.ProviderSpringDataRepository;
import com.reportplatform.core.provider.infrastructure.readmodel.ProviderReadModelAdapter;
import com.reportplatform.core.provider.infrastructure.security.ApiKeyGeneratorAdapter;
import com.reportplatform.core.provider.infrastructure.security.HashServiceApiKeyHasherAdapter;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class ProviderAdapterConfig {

    @Bean
    ProviderRepository providerRepository(ProviderSpringDataRepository sd) {
        return new ProviderRepositoryAdapter(sd);
    }

    @Bean
    ProviderReadModel providerReadModel(JdbcTemplate jdbc) {
        return new ProviderReadModelAdapter(jdbc);
    }

    @Bean
    ProviderEventPublisher providerEventPublisher(ApplicationEventPublisher springPub) {
        return new ProviderEventPublisherAdapter(springPub);
    }

    @Bean
    ApiKeyGenerator providerApiKeyGenerator(
            com.reportplatform.core.platform.security.crypto.ApiKeyGenerator platformGen) {
        return new ApiKeyGeneratorAdapter(platformGen);
    }

    @Bean
    ApiKeyHasher providerApiKeyHasher(HashService hashService) {
        return new HashServiceApiKeyHasherAdapter(hashService);
    }
}
