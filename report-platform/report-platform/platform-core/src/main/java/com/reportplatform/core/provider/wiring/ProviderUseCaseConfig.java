package com.reportplatform.core.provider.wiring;

import com.reportplatform.core.provider.application.port.in.*;
import com.reportplatform.core.provider.application.port.out.*;
import com.reportplatform.core.provider.application.usecase.*;
import com.reportplatform.core.provider.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ProviderUseCaseConfig {

    @Bean
    RegisterProviderUseCase registerProviderUseCase(ProviderRepository r, ProviderEventPublisher p,
                                                    ApiKeyGenerator g, ApiKeyHasher h) {
        return new TransactionalRegisterProviderUseCase(new RegisterProviderUseCaseImpl(r, p, g, h));
    }

    @Bean
    RotateProviderApiKeyUseCase rotateProviderApiKeyUseCase(ProviderRepository r, ProviderEventPublisher p,
                                                            ApiKeyGenerator g, ApiKeyHasher h) {
        return new TransactionalRotateProviderApiKeyUseCase(new RotateProviderApiKeyUseCaseImpl(r, p, g, h));
    }

    @Bean
    UpdateProviderUseCase updateProviderUseCase(ProviderRepository r) {
        return new TransactionalUpdateProviderUseCase(new UpdateProviderUseCaseImpl(r));
    }

    @Bean
    DeactivateProviderUseCase deactivateProviderUseCase(ProviderRepository r, ProviderEventPublisher p) {
        return new TransactionalDeactivateProviderUseCase(new DeactivateProviderUseCaseImpl(r, p));
    }

    @Bean
    GetProviderUseCase getProviderUseCase(ProviderReadModel rm) {
        return new GetProviderUseCaseImpl(rm);
    }

    @Bean
    ListProvidersUseCase listProvidersUseCase(ProviderReadModel rm) {
        return new ListProvidersUseCaseImpl(rm);
    }

    @Bean
    AuthenticateProviderUseCase authenticateProviderUseCase(ProviderRepository r, ApiKeyHasher h) {
        // read-only — không cần transaction decorator
        return new AuthenticateProviderUseCaseImpl(r, h);
    }
}
