package com.workflowplatform.core.infrastructure.redis.cache;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Default implementation of {@link CacheService} backed by
 * {@link RedisTemplate}.
 */
@Service
@RequiredArgsConstructor
public class CacheServiceImpl implements CacheService {

    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public <T> void set(String key, T value, Duration ttl) {
        // Step 1: store the value with the given TTL
        redisTemplate.opsForValue().set(key, value, ttl);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(String key, Class<T> type) {
        // Step 1: read the raw value and cast if present
        Object value = redisTemplate.opsForValue().get(key);
        return value == null ? null : (T) value;
    }

    @Override
    public void evict(String key) {
        // Step 1: remove the key immediately
        redisTemplate.delete(key);
    }

    @Override
    public Long increment(String key) {
        // Thực hiện phép cộng nguyên tử trực tiếp trên Redis (thread-safe)
        return redisTemplate.opsForValue().increment(key);
    }

    @Override
    public void expire(String key, Duration ttl) {
        redisTemplate.expire(key, ttl);
    }
}
