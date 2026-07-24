package com.reportplatform.core.platform.cache.redis;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Objects;

/** Wrapper counter Redis ở tầng platform (dùng cho quota/rate-limit). */
@Component
public class RedisTemplateWrapper {
    private final StringRedisTemplate redis;
    public RedisTemplateWrapper(StringRedisTemplate redis) { this.redis = Objects.requireNonNull(redis); }
    public long increment(String key) { Long v = redis.opsForValue().increment(key); return v == null ? 0L : v; }
    public void decrement(String key) { redis.opsForValue().decrement(key); }
    public void expire(String key, Duration ttl) { redis.expire(key, ttl); }
}
