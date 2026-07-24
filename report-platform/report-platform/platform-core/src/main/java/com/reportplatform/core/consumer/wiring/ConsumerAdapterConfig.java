package com.reportplatform.core.consumer.wiring;

import com.reportplatform.core.consumer.application.port.out.ApiKeyGenerator;
import com.reportplatform.core.consumer.application.port.out.ApiKeyHasher;
import com.reportplatform.core.consumer.application.port.out.ConsumerEventPublisher;
import com.reportplatform.core.consumer.application.port.out.ConsumerReadModel;
import com.reportplatform.core.consumer.application.port.out.ConsumerRepository;
import com.reportplatform.core.consumer.application.port.out.WebhookSecretGenerator;
import com.reportplatform.core.consumer.infrastructure.messaging.ConsumerEventPublisherAdapter;
import com.reportplatform.core.consumer.infrastructure.persistence.repository.ConsumerRepositoryAdapter;
import com.reportplatform.core.consumer.infrastructure.persistence.repository.ConsumerSpringDataRepository;
import com.reportplatform.core.consumer.infrastructure.readmodel.ConsumerReadModelAdapter;
import com.reportplatform.core.consumer.infrastructure.security.ApiKeyGeneratorAdapter;
import com.reportplatform.core.consumer.infrastructure.security.HashServiceApiKeyHasherAdapter;
import com.reportplatform.core.consumer.infrastructure.security.SecureRandomWebhookSecretGeneratorAdapter;
import com.reportplatform.core.platform.security.crypto.HashService;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class ConsumerAdapterConfig {

    @Bean
    ConsumerRepository consumerRepository(ConsumerSpringDataRepository sd) {
        return new ConsumerRepositoryAdapter(sd);
    }

    @Bean
    ConsumerReadModel consumerReadModel(JdbcTemplate jdbc) {
        return new ConsumerReadModelAdapter(jdbc);
    }

    @Bean
    ConsumerEventPublisher consumerEventPublisher(ApplicationEventPublisher pub) {
        return new ConsumerEventPublisherAdapter(pub);
    }

    @Bean
    ApiKeyGenerator consumerApiKeyGenerator(
            com.reportplatform.core.platform.security.crypto.ApiKeyGenerator platformGen) {
        return new ApiKeyGeneratorAdapter(platformGen);
    }

    @Bean
    ApiKeyHasher consumerApiKeyHasher(HashService hashService) {
        return new HashServiceApiKeyHasherAdapter(hashService);
    }

    @Bean
    WebhookSecretGenerator consumerWebhookSecretGenerator(HashService hashService) {
        return new SecureRandomWebhookSecretGeneratorAdapter(hashService);
    }
}
