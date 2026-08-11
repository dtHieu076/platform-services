package com.reportplatform.core.provider.application.usecase;

import com.reportplatform.core.provider.application.command.RegisterProviderCommand;
import com.reportplatform.core.provider.application.port.in.RegisterProviderUseCase;
import com.reportplatform.core.provider.application.port.out.ApiKeyGenerator;
import com.reportplatform.core.provider.application.port.out.ApiKeyHasher;
import com.reportplatform.core.provider.application.port.out.ProviderEventPublisher;
import com.reportplatform.core.provider.application.port.out.ProviderRepository;
import com.reportplatform.core.provider.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.provider.application.view.ProviderRegisteredView;
import com.reportplatform.core.provider.domain.exception.DuplicateProviderCodeException;
import com.reportplatform.core.provider.domain.exception.TenantNotActiveForRegistrationException;
import com.reportplatform.core.provider.domain.model.ApiKeyHash;
import com.reportplatform.core.provider.domain.model.CallbackUrl;
import com.reportplatform.core.provider.domain.model.Provider;
import com.reportplatform.core.provider.domain.model.ProviderCode;
import com.reportplatform.core.provider.domain.model.RetryPolicy;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.Objects;

public final class RegisterProviderUseCaseImpl implements RegisterProviderUseCase {

    private final ProviderRepository repository;
    private final ProviderEventPublisher publisher;
    private final ApiKeyGenerator keyGenerator;
    private final ApiKeyHasher keyHasher;
    private final TenantStatusLookupPort tenantStatusLookup;

    public RegisterProviderUseCaseImpl(ProviderRepository r, ProviderEventPublisher p,
                                       ApiKeyGenerator g, ApiKeyHasher h,
                                       TenantStatusLookupPort tenantStatusLookup) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
        this.keyGenerator = Objects.requireNonNull(g);
        this.keyHasher = Objects.requireNonNull(h);
        this.tenantStatusLookup = Objects.requireNonNull(tenantStatusLookup, "tenantStatusLookup");
    }

    @Override
    public ProviderRegisteredView execute(RegisterProviderCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TenantId tenantId = TenantId.of(cmd.tenantId());

        // [S4/G1] Chỉ cho đăng ký khi tenant ACTIVE.
        if (!tenantStatusLookup.isActive(tenantId.value())) {
            throw new TenantNotActiveForRegistrationException(tenantId.value());
        }

        ProviderCode code = ProviderCode.of(cmd.providerCode());
        if (repository.existsByTenantAndCode(tenantId, code)) {
            throw new DuplicateProviderCodeException(tenantId, code);        // S2 → 409
        }
        RetryPolicy policy = new RetryPolicy(cmd.retryStrategy(), cmd.retryMaxAttempts(),
                cmd.retryInitialDelayMs(), cmd.retryMaxDelayMs());
        CallbackUrl url = cmd.callbackUrl() == null ? null : CallbackUrl.of(cmd.callbackUrl());

        ApiKeyGenerator.GeneratedApiKey generated = keyGenerator.generate();
        ApiKeyHash hash = keyHasher.hash(generated.rawKey());
        ApiKeyPrefix prefix = ApiKeyPrefix.of(generated.prefix());

        Provider provider = Provider.register(tenantId, code, cmd.name(), cmd.description(),
                hash, prefix, policy, url);
        Provider saved = repository.save(provider);
        publisher.publishAll(saved.pullDomainEvents());   // audit PROVIDER_REGISTERED (S1)

        return new ProviderRegisteredView(ProviderViewFactory.of(saved), generated.rawKey());
    }
}
