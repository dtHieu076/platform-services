package com.reportplatform.core.provider.infrastructure.cache;

import com.reportplatform.core.platform.cache.redis.RedisJsonCache;
import com.reportplatform.core.provider.application.port.out.ApiKeyAuthCachePort;
import com.reportplatform.core.provider.application.port.out.CachedProviderAuth;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** A+E1 adapter (prefix "pak" = Provider ApiKey). */
public final class RedisApiKeyAuthCacheAdapter implements ApiKeyAuthCachePort {

    private static final String V   = "pak:v:";
    private static final String IDP = "pak:idx:provider:";
    private static final String IDT = "pak:idx:tenant:";

    private final RedisJsonCache cache;
    private final Duration ttl;

    public RedisApiKeyAuthCacheAdapter(RedisJsonCache cache, Duration ttl) {
        this.cache = Objects.requireNonNull(cache, "cache");
        this.ttl = Objects.requireNonNull(ttl, "ttl");
    }

    @Override
    public Optional<CachedProviderAuth> get(ApiKeyPrefix prefix) {
        return cache.getJson(V + prefix.value(), CachedProviderAuth.class);
    }

    @Override
    public void put(ApiKeyPrefix prefix, CachedProviderAuth value) {
        String p = prefix.value();
        cache.putJson(V + p, value, ttl);
        cache.putValue(IDP + value.providerId(), p, ttl);
        cache.setAdd(IDT + value.tenantId(), p, ttl);
    }

    @Override
    public void evictByProviderId(UUID providerId) {
        String idp = IDP + providerId;
        Optional<String> prefix = cache.getValue(idp);
        prefix.ifPresent(p -> {
            cache.getJson(V + p, CachedProviderAuth.class)
                    .ifPresent(entry -> cache.setRemove(IDT + entry.tenantId(), p));
            cache.delete(V + p);
        });
        cache.delete(idp);
    }

    @Override
    public void evictByTenantId(UUID tenantId) {
        String idt = IDT + tenantId;
        for (String p : cache.setMembers(idt)) {
            cache.getJson(V + p, CachedProviderAuth.class)
                    .ifPresent(entry -> cache.delete(IDP + entry.providerId()));
            cache.delete(V + p);
        }
        cache.delete(idt);
    }
}
