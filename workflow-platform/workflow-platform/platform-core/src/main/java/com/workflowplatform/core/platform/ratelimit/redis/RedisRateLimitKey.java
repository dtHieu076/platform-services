package com.workflowplatform.core.platform.ratelimit.redis;

import com.workflowplatform.core.shared.application.port.out.RateLimitPort;

/** Namespace builder for Redis rate-limit counters. */
public final class RedisRateLimitKey {
    private static final String PREFIX = "platform-rate-limit:";

    private RedisRateLimitKey() {
    }

    public static String of(String key) {
        return PREFIX + RateLimitPort.requireKey(key);
    }
}
