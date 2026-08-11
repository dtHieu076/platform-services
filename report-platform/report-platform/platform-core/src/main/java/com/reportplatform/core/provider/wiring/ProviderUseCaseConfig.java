package com.reportplatform.core.provider.wiring;

import com.reportplatform.core.provider.application.port.in.*;
import com.reportplatform.core.provider.application.port.out.*;
import com.reportplatform.core.provider.application.usecase.*;
import com.reportplatform.core.provider.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ProviderUseCaseConfig {

    /** US-10 G1 — GIỮ NGUYÊN: register + tenant status check. */
    @Bean
    RegisterProviderUseCase registerProviderUseCase(ProviderRepository r, ProviderEventPublisher p,
                                                    ApiKeyGenerator g, ApiKeyHasher h,
                                                    TenantStatusLookupPort tenantStatusLookup) {
        return new TransactionalRegisterProviderUseCase(
                new RegisterProviderUseCaseImpl(r, p, g, h, tenantStatusLookup));
    }

    @Bean
    RotateProviderApiKeyUseCase rotateProviderApiKeyUseCase(ProviderRepository r, ProviderEventPublisher p,
                                                            ApiKeyGenerator g, ApiKeyHasher h) {
        return new TransactionalRotateProviderApiKeyUseCase(new RotateProviderApiKeyUseCaseImpl(r, p, g, h));
    }

    /** US-11 G1b — update bean thêm ProviderEventPublisher (phát ProviderProfileUpdatedEvent). */
    @Bean
    UpdateProviderUseCase updateProviderUseCase(ProviderRepository r, ProviderEventPublisher p) {
        return new TransactionalUpdateProviderUseCase(new UpdateProviderUseCaseImpl(r, p));
    }

    @Bean
    DeactivateProviderUseCase deactivateProviderUseCase(ProviderRepository r, ProviderEventPublisher p) {
        return new TransactionalDeactivateProviderUseCase(new DeactivateProviderUseCaseImpl(r, p));
    }

    /** US-12 — test callback (read + network I/O, KHÔNG transactional). */
    @Bean
    TestProviderCallbackUseCase testProviderCallbackUseCase(ProviderReadModel readModel,
                                                            CallbackProbePort callbackProbePort) {
        return new TestProviderCallbackUseCaseImpl(readModel, callbackProbePort);
    }

    @Bean
    GetProviderUseCase getProviderUseCase(ProviderReadModel rm) {
        return new GetProviderUseCaseImpl(rm);
    }

    @Bean
    ListProvidersUseCase listProvidersUseCase(ProviderReadModel rm) {
        return new ListProvidersUseCaseImpl(rm);
    }

    /** US-03 GĐ1+GĐ2 — GIỮ NGUYÊN: tenant-status check + read-through cache. */
    @Bean
    AuthenticateProviderUseCase authenticateProviderUseCase(ProviderRepository r, ApiKeyHasher h,
                                                            TenantStatusLookupPort tenantStatusLookup,
                                                            ApiKeyAuthCachePort apiKeyAuthCache) {
        return new AuthenticateProviderUseCaseImpl(r, h, tenantStatusLookup, apiKeyAuthCache);
    }
}
