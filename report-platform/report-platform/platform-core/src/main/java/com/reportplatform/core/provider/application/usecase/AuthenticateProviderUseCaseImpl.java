package com.reportplatform.core.provider.application.usecase;

import com.reportplatform.core.provider.application.command.AuthenticateProviderCommand;
import com.reportplatform.core.provider.application.port.in.AuthenticateProviderUseCase;
import com.reportplatform.core.provider.application.port.out.ApiKeyHasher;
import com.reportplatform.core.provider.application.port.out.ProviderRepository;
import com.reportplatform.core.provider.application.view.AuthenticatedProviderView;
import com.reportplatform.core.provider.domain.exception.InvalidProviderApiKeyException;
import com.reportplatform.core.provider.domain.model.Provider;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;

import java.util.Objects;

/**
 * §12 — trả UnauthorizedException khi apiKey invalid HOẶC provider INACTIVE.
 * KHÔNG phân biệt để tránh leak information.
 */
public final class AuthenticateProviderUseCaseImpl implements AuthenticateProviderUseCase {

    private final ProviderRepository repository;
    private final ApiKeyHasher hasher;

    public AuthenticateProviderUseCaseImpl(ProviderRepository r, ApiKeyHasher h) {
        this.repository = Objects.requireNonNull(r);
        this.hasher = Objects.requireNonNull(h);
    }

    @Override
    public AuthenticatedProviderView execute(AuthenticateProviderCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        String rawKey = cmd.rawApiKey();
        if (rawKey == null || rawKey.length() < 13) {
            throw new InvalidProviderApiKeyException();
        }
        ApiKeyPrefix prefix;
        try {
            prefix = ApiKeyPrefix.fromRawKey(rawKey);
        } catch (RuntimeException ex) {
            throw new InvalidProviderApiKeyException();
        }
        Provider p = repository.findByApiKeyPrefix(prefix)
                .orElseThrow(InvalidProviderApiKeyException::new);
        if (!p.status().canAuthenticate()) throw new InvalidProviderApiKeyException();
        if (!hasher.matches(rawKey, p.apiKeyHash())) throw new InvalidProviderApiKeyException();
        return new AuthenticatedProviderView(p.id().value(), p.tenantId().value(),
                p.providerCode().value());
    }
}
