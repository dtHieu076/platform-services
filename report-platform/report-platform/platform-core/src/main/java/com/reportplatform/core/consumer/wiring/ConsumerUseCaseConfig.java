package com.reportplatform.core.consumer.wiring;

import com.reportplatform.core.consumer.application.port.in.*;
import com.reportplatform.core.consumer.application.port.out.*;
import com.reportplatform.core.consumer.application.usecase.*;
import com.reportplatform.core.consumer.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ConsumerUseCaseConfig {

    @Bean
    RegisterConsumerUseCase registerConsumerUseCase(ConsumerRepository r, ConsumerEventPublisher p,
                                                    ApiKeyGenerator kg, ApiKeyHasher kh,
                                                    WebhookSecretGenerator sg) {
        return new TransactionalRegisterConsumerUseCase(
                new RegisterConsumerUseCaseImpl(r, p, kg, kh, sg));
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

    @Bean
    UpdateConsumerUseCase updateConsumerUseCase(ConsumerRepository r, WebhookSecretGenerator sg) {
        return new TransactionalUpdateConsumerUseCase(new UpdateConsumerUseCaseImpl(r, sg));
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

    @Bean
    AuthenticateConsumerUseCase authenticateConsumerUseCase(ConsumerRepository r, ApiKeyHasher h) {
        return new AuthenticateConsumerUseCaseImpl(r, h);
    }
}
