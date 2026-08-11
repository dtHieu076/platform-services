package com.reportplatform.core.platform.cache.redis;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Helper kỹ thuật (platform): cache 1 object JSON theo key + index-set để evict theo nhóm.
 * Dùng StringRedisTemplate (chia sẻ đa node) + ObjectMapper. KHÔNG có logic nghiệp vụ.
 */
@Component
public class RedisJsonCache {

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public RedisJsonCache(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = Objects.requireNonNull(redis, "redis");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    // ---- value JSON ----
    public <T> void putJson(String key, T value, Duration ttl) {
        try {
            redis.opsForValue().set(key, objectMapper.writeValueAsString(value), ttl);
        } catch (Exception e) {
            throw new RuntimeException("RedisJsonCache putJson failed: " + key, e);
        }
    }

    public <T> Optional<T> getJson(String key, Class<T> type) {
        String raw = redis.opsForValue().get(key);
        if (raw == null) return Optional.empty();
        try {
            return Optional.of(objectMapper.readValue(raw, type));
        } catch (Exception e) {
            // Payload hỏng/không parse được → coi như miss (an toàn) + dọn.
            redis.delete(key);
            return Optional.empty();
        }
    }

    public void delete(String key) {
        redis.delete(key);
    }

    // ---- plain string pointer ----
    public void putValue(String key, String value, Duration ttl) {
        redis.opsForValue().set(key, value, ttl);
    }

    public Optional<String> getValue(String key) {
        return Optional.ofNullable(redis.opsForValue().get(key));
    }

    // ---- index set (tenantId -> {prefix...}) ----
    public void setAdd(String setKey, String member, Duration ttl) {
        redis.opsForSet().add(setKey, member);
        redis.expire(setKey, ttl);
    }

    public Set<String> setMembers(String setKey) {
        Set<String> m = redis.opsForSet().members(setKey);
        return m == null ? Set.of() : m;
    }

    public void setRemove(String setKey, String member) {
        redis.opsForSet().remove(setKey, member);
    }
}
