package com.reportplatform.core.provider.application.usecase;

import com.reportplatform.core.provider.application.command.AuthenticateProviderCommand;
import com.reportplatform.core.provider.application.port.in.AuthenticateProviderUseCase;
import com.reportplatform.core.provider.application.port.out.ApiKeyAuthCachePort;
import com.reportplatform.core.provider.application.port.out.ApiKeyHasher;
import com.reportplatform.core.provider.application.port.out.CachedProviderAuth;
import com.reportplatform.core.provider.application.port.out.ProviderRepository;
import com.reportplatform.core.provider.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.provider.application.view.AuthenticatedProviderView;
import com.reportplatform.core.provider.domain.exception.InvalidProviderApiKeyException;
import com.reportplatform.core.provider.domain.exception.TenantAccessSuspendedException;
import com.reportplatform.core.provider.domain.model.ApiKeyHash;
import com.reportplatform.core.provider.domain.model.Provider;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;

import java.util.Objects;
import java.util.Optional;

public final class AuthenticateProviderUseCaseImpl implements AuthenticateProviderUseCase {

    private final ProviderRepository repository;
    private final ApiKeyHasher hasher;
    private final TenantStatusLookupPort tenantStatusLookup;
    private final ApiKeyAuthCachePort cache;

    public AuthenticateProviderUseCaseImpl(ProviderRepository r, ApiKeyHasher h,
                                           TenantStatusLookupPort tenantStatusLookup,
                                           ApiKeyAuthCachePort cache) {
        this.repository = Objects.requireNonNull(r);
        this.hasher = Objects.requireNonNull(h);
        this.tenantStatusLookup = Objects.requireNonNull(tenantStatusLookup, "tenantStatusLookup");
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    @Override
    public AuthenticatedProviderView execute(AuthenticateProviderCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        String rawKey = cmd.rawApiKey();
        if (rawKey == null || rawKey.length() < 13) throw new InvalidProviderApiKeyException();
        ApiKeyPrefix prefix;
        try { prefix = ApiKeyPrefix.fromRawKey(rawKey); }
        catch (RuntimeException ex) { throw new InvalidProviderApiKeyException(); }

        Optional<CachedProviderAuth> cached = cache.get(prefix);
        if (cached.isPresent()) {
            CachedProviderAuth p = cached.get();
            if (!hasher.matches(rawKey, ApiKeyHash.of(p.apiKeyHash()))) {
                throw new InvalidProviderApiKeyException();          // 401
            }
            if (!p.providerActive()) throw new InvalidProviderApiKeyException(); // 401
            if (!p.tenantActive()) throw new TenantAccessSuspendedException(p.tenantId()); // 403
            return new AuthenticatedProviderView(p.providerId(), p.tenantId(), p.providerCode());
        }

        Provider p = repository.findByApiKeyPrefix(prefix)
                .orElseThrow(InvalidProviderApiKeyException::new);
        boolean providerActive = p.status().canAuthenticate();
        boolean matched = hasher.matches(rawKey, p.apiKeyHash());
        if (!providerActive || !matched) {
            throw new InvalidProviderApiKeyException();              // 401 — không cache
        }
        boolean tenantActive = tenantStatusLookup.isActive(p.tenantId().value());

        cache.put(prefix, new CachedProviderAuth(
                p.id().value(), p.tenantId().value(), p.providerCode().value(),
                p.apiKeyHash().value(), true, tenantActive));

        if (!tenantActive) throw new TenantAccessSuspendedException(p.tenantId().value()); // 403
        return new AuthenticatedProviderView(p.id().value(), p.tenantId().value(),
                p.providerCode().value());
    }
}
