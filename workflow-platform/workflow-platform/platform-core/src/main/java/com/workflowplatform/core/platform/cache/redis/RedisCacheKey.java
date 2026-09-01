package com.workflowplatform.core.platform.cache.redis;

import com.workflowplatform.core.shared.application.port.out.CachePort;

/**
 * Technical Redis namespace for entries managed through {@link CachePort}.
 */
public final class RedisCacheKey {

    private static final String PREFIX = "platform-cache:";

    private RedisCacheKey() {
    }

    public static String of(String key) {
        return PREFIX + CachePort.requireKey(key);
    }
}