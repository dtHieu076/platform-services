package com.reportplatform.core.consumer.wiring;

import com.reportplatform.core.consumer.application.port.in.*;
import com.reportplatform.core.consumer.application.port.out.*;
import com.reportplatform.core.consumer.application.usecase.*;
import com.reportplatform.core.consumer.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ConsumerUseCaseConfig {

    /** US-07 G1 — GIỮ NGUYÊN: register + tenant status check. */
    @Bean
    RegisterConsumerUseCase registerConsumerUseCase(ConsumerRepository r, ConsumerEventPublisher p,
                                                    ApiKeyGenerator kg, ApiKeyHasher kh,
                                                    WebhookSecretGenerator sg,
                                                    TenantStatusLookupPort tenantStatusLookup) {
        return new TransactionalRegisterConsumerUseCase(
                new RegisterConsumerUseCaseImpl(r, p, kg, kh, sg, tenantStatusLookup));
    }

    @Bean
    RotateConsumerApiKeyUseCase rotateConsumerApiKeyUseCase(ConsumerRepository r, ConsumerEventPublisher p,
                                                            ApiKeyGenerator kg, ApiKeyHasher kh) {
        return new TransactionalRotateConsumerApiKeyUseCase(
                new RotateConsumerApiKeyUseCaseImpl(r, p, kg, kh));
    }

    @Bean
    RotateConsumerWebhookSecretUseCase rotateConsumerWebhookSecretUseCase(
            ConsumerRepository r, ConsumerEventPublisher p, WebhookSecretGenerator sg) {
        return new TransactionalRotateConsumerWebhookSecretUseCase(
                new RotateConsumerWebhookSecretUseCaseImpl(r, p, sg));
    }

    /** US-08 G1b — update bean thêm ConsumerEventPublisher (phát ConsumerProfileUpdatedEvent). */
    @Bean
    UpdateConsumerUseCase updateConsumerUseCase(ConsumerRepository r, WebhookSecretGenerator sg,
                                                ConsumerEventPublisher p) {
        return new TransactionalUpdateConsumerUseCase(new UpdateConsumerUseCaseImpl(r, sg, p));
    }

    @Bean
    DeactivateConsumerUseCase deactivateConsumerUseCase(ConsumerRepository r, ConsumerEventPublisher p) {
        return new TransactionalDeactivateConsumerUseCase(new DeactivateConsumerUseCaseImpl(r, p));
    }

    @Bean
    GetConsumerUseCase getConsumerUseCase(ConsumerReadModel rm) {
        return new GetConsumerUseCaseImpl(rm);
    }

    @Bean
    ListConsumersUseCase listConsumersUseCase(ConsumerReadModel rm) {
        return new ListConsumersUseCaseImpl(rm);
    }

    /** US-03 GĐ1+GĐ2 — GIỮ NGUYÊN: tenant-status check + read-through cache. */
    @Bean
    AuthenticateConsumerUseCase authenticateConsumerUseCase(ConsumerRepository r, ApiKeyHasher h,
                                                            TenantStatusLookupPort tenantStatusLookup,
                                                            ApiKeyAuthCachePort apiKeyAuthCache) {
        return new AuthenticateConsumerUseCaseImpl(r, h, tenantStatusLookup, apiKeyAuthCache);
    }
}
