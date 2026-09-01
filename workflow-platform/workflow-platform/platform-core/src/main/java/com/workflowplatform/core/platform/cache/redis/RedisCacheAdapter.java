package com.workflowplatform.core.platform.cache.redis;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import org.springframework.data.redis.core.RedisTemplate;

import com.workflowplatform.core.shared.application.port.out.CachePort;

/** Redis implementation of the shared cache contract. */
public final class RedisCacheAdapter implements CachePort {

    private final RedisTemplate<String, Object> redisTemplate;

    public RedisCacheAdapter(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = Objects.requireNonNull(redisTemplate, "redisTemplate");
    }

    @Override
    public void put(String key, Object value, Duration ttl) {
        Object requiredValue = CachePort.requireValue(value);
        Duration requiredTtl = CachePort.requireTtl(ttl);

        redisTemplate.opsForValue().set(
                RedisCacheKey.of(key),
                requiredValue,
                requiredTtl
        );
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> expectedType) {
        Class<T> requiredType = CachePort.requireType(expectedType);
        String redisKey = RedisCacheKey.of(key);

        Object value = redisTemplate.opsForValue().get(redisKey);

        if (value == null) {
            return Optional.empty();
        }

        if (!requiredType.isInstance(value)) {
            redisTemplate.delete(redisKey);
            return Optional.empty();
        }

        return Optional.of(requiredType.cast(value));
    }

    @Override
    public void evict(String key) {
        redisTemplate.delete(RedisCacheKey.of(key));
    }
}