package com.reportplatform.core.consumer.infrastructure.cache;

import com.reportplatform.core.consumer.application.port.out.ApiKeyAuthCachePort;
import com.reportplatform.core.consumer.application.port.out.CachedConsumerAuth;
import com.reportplatform.core.platform.cache.redis.RedisJsonCache;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * A+E1 adapter. Key/index (prefix "cak" = Consumer ApiKey):
 *   cak:v:{prefix}            → JSON CachedConsumerAuth
 *   cak:idx:consumer:{id}     → prefix (string, để evict khi rotate/deactivate)
 *   cak:idx:tenant:{tenantId} → SET {prefix} (để evict khi tenant đổi status)
 */
public final class RedisApiKeyAuthCacheAdapter implements ApiKeyAuthCachePort {

    private static final String V   = "cak:v:";
    private static final String IDC = "cak:idx:consumer:";
    private static final String IDT = "cak:idx:tenant:";

    private final RedisJsonCache cache;
    private final Duration ttl;

    public RedisApiKeyAuthCacheAdapter(RedisJsonCache cache, Duration ttl) {
        this.cache = Objects.requireNonNull(cache, "cache");
        this.ttl = Objects.requireNonNull(ttl, "ttl");
    }

    @Override
    public Optional<CachedConsumerAuth> get(ApiKeyPrefix prefix) {
        return cache.getJson(V + prefix.value(), CachedConsumerAuth.class);
    }

    @Override
    public void put(ApiKeyPrefix prefix, CachedConsumerAuth value) {
        String p = prefix.value();
        cache.putJson(V + p, value, ttl);
        cache.putValue(IDC + value.consumerId(), p, ttl);
        cache.setAdd(IDT + value.tenantId(), p, ttl);
    }

    @Override
    public void evictByConsumerId(UUID consumerId) {
        String idc = IDC + consumerId;
        Optional<String> prefix = cache.getValue(idc);
        prefix.ifPresent(p -> {
            // đọc entry để biết tenantId → gỡ khỏi index tenant
            cache.getJson(V + p, CachedConsumerAuth.class)
                    .ifPresent(entry -> cache.setRemove(IDT + entry.tenantId(), p));
            cache.delete(V + p);
        });
        cache.delete(idc);
    }

    @Override
    public void evictByTenantId(UUID tenantId) {
        String idt = IDT + tenantId;
        for (String p : cache.setMembers(idt)) {
            cache.getJson(V + p, CachedConsumerAuth.class)
                    .ifPresent(entry -> cache.delete(IDC + entry.consumerId()));
            cache.delete(V + p);
        }
        cache.delete(idt);
    }
}
