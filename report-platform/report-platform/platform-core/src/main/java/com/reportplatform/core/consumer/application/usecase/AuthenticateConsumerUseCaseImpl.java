package com.reportplatform.core.consumer.application.usecase;

import com.reportplatform.core.consumer.application.command.AuthenticateConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.AuthenticateConsumerUseCase;
import com.reportplatform.core.consumer.application.port.out.ApiKeyAuthCachePort;
import com.reportplatform.core.consumer.application.port.out.ApiKeyHasher;
import com.reportplatform.core.consumer.application.port.out.CachedConsumerAuth;
import com.reportplatform.core.consumer.application.port.out.ConsumerRepository;
import com.reportplatform.core.consumer.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.consumer.application.view.AuthenticatedConsumerView;
import com.reportplatform.core.consumer.domain.exception.InvalidConsumerApiKeyException;
import com.reportplatform.core.consumer.domain.exception.TenantAccessSuspendedException;
import com.reportplatform.core.consumer.domain.model.ApiKeyHash;
import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;

import java.util.Objects;
import java.util.Optional;

/*
 * US-03 — Xác thực request tại entrypoint
 */
public final class AuthenticateConsumerUseCaseImpl implements AuthenticateConsumerUseCase {

    private final ConsumerRepository repository;
    private final ApiKeyHasher hasher;
    private final TenantStatusLookupPort tenantStatusLookup;
    private final ApiKeyAuthCachePort cache;

    public AuthenticateConsumerUseCaseImpl(ConsumerRepository r, ApiKeyHasher h,
            TenantStatusLookupPort tenantStatusLookup,
            ApiKeyAuthCachePort cache) {
        this.repository = Objects.requireNonNull(r);
        this.hasher = Objects.requireNonNull(h);
        this.tenantStatusLookup = Objects.requireNonNull(tenantStatusLookup, "tenantStatusLookup");
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    @Override
    public AuthenticatedConsumerView execute(AuthenticateConsumerCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        String rawKey = cmd.rawApiKey();

        // us03-ac2: API key sai/ Không tồn tại
        if (rawKey == null || rawKey.length() < 13) throw new InvalidConsumerApiKeyException();
        ApiKeyPrefix prefix;
        try { prefix = ApiKeyPrefix.fromRawKey(rawKey); }
        catch (RuntimeException e) { throw new InvalidConsumerApiKeyException(); }

        Optional<CachedConsumerAuth> cached = cache.get(prefix);
        if (cached.isPresent()) {
            CachedConsumerAuth c = cached.get();
            // us03-ac2: API key sai/ Không tồn tại
            if (!hasher.matches(rawKey, ApiKeyHash.of(c.apiKeyHash()))) {
                throw new InvalidConsumerApiKeyException(); // S2 → 401
            }
            // us03-ac3: Registration INACTIVE
            if (!c.consumerActive())
                throw new InvalidConsumerApiKeyException();
            // us03-ac4: Tenant SUSPENDED
            if (!c.tenantActive())
                throw new TenantAccessSuspendedException(c.tenantId());
            return new AuthenticatedConsumerView(c.consumerId(), c.tenantId(), c.consumerCode());
        }

        // MISS → DB
        Consumer c = repository.findByApiKeyPrefix(prefix)
                .orElseThrow(InvalidConsumerApiKeyException::new);
        boolean consumerActive = c.status().canAuthenticate();
        boolean matched = hasher.matches(rawKey, c.apiKeyHash());
        if (!consumerActive || !matched) {
            throw new InvalidConsumerApiKeyException(); // 401 — không cache
        }
        boolean tenantActive = tenantStatusLookup.isActive(c.tenantId().value());

        // us03-ac6: Cache invalidation sau rotate/deactivate
        cache.put(prefix, new CachedConsumerAuth(
                c.id().value(), c.tenantId().value(), c.consumerCode().value(),
                c.apiKeyHash().value(), true, tenantActive));

        if (!tenantActive)
            throw new TenantAccessSuspendedException(c.tenantId().value()); // 403
        return new AuthenticatedConsumerView(c.id().value(), c.tenantId().value(),
                c.consumerCode().value());
    }
}
