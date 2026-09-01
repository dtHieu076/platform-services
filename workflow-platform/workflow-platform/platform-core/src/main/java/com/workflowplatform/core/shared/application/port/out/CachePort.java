package com.workflowplatform.core.shared.application.port.out;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/* Technology-neutral contract for temporary key-value caching. */
public interface CachePort {

    void put(String key, Object value, Duration ttl);

    <T> Optional<T> get(String key, Class<T> expectedType);

    void evict(String key);

    static String requireKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("CACHE_KEY_REQUIRED");
        }
        return key.trim();
    }

    static Object requireValue(Object value) {
        return Objects.requireNonNull(value, "cacheValue");
    }

    static Duration requireTtl(Duration ttl) {
        Objects.requireNonNull(ttl, "cacheTtl");

        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("CACHE_TTL_MUST_BE_POSITIVE");
        }

        return ttl;
    }

    static <T> Class<T> requireType(Class<T> expectedType) {
        return Objects.requireNonNull(expectedType, "expectedType");
    }
}