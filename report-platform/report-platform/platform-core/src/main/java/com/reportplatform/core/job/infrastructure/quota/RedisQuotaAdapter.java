package com.reportplatform.core.job.infrastructure.quota;

import com.reportplatform.core.job.application.port.out.QuotaPort;
import com.reportplatform.core.platform.cache.redis.RedisTemplateWrapper;

import java.util.Objects;
import java.util.UUID;

/**
 * Impl {@link QuotaPort} bằng Redis counter (concurrent jobs per tenant).
 *
 * <p>platform.cache.redis.RedisTemplateWrapper BẮT BUỘC expose:
 * <pre>
 *   long increment(String key);
 *   void decrement(String key);
 *   void expire(String key, java.time.Duration ttl);
 * </pre>
 *
 * <p>MVP: chỉ giới hạn concurrent jobs (increment/decrement). Rate-limit per-min và
 * daily quota có thể thêm bằng sliding window — ghi TODO.
 */
public final class RedisQuotaAdapter implements QuotaPort {

    private static final String KEY_PREFIX = "quota:concurrent:";
    // MVP hard-code; production nên đọc từ tenant.quota qua cross-feature port.
    private static final long MAX_CONCURRENT = 20;

    private final RedisTemplateWrapper redis;

    public RedisQuotaAdapter(RedisTemplateWrapper redis) {
        this.redis = Objects.requireNonNull(redis);
    }

    @Override
    public boolean tryAcquire(UUID tenantId) {
        String key = KEY_PREFIX + tenantId;
        long current = redis.increment(key);
        if (current > MAX_CONCURRENT) {
            redis.decrement(key);   // rollback
            return false;
        }
        return true;
    }

    @Override
    public void release(UUID tenantId) {
        redis.decrement(KEY_PREFIX + tenantId);
    }
}
