package com.yourplatform.core.infrastructure.redis;

import java.time.Duration;

/** Generic short-lived cache used by features that need to avoid repeated DB round-trips. */
public interface CacheService {

    <T> void set(String key, T value, Duration ttl);

    <T> T get(String key, Class<T> type);

    void evict(String key);
}
