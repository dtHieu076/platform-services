package com.workflowplatform.core.infrastructure.redis.ratelimit;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Objects;

/**
 * Default implementation of {@link RateLimitService}.
 * Throughput limiting uses a simple fixed-window counter reset every second
 * (an approximation of a token bucket, sufficient for the platform's
 * dispatch-side rate limiting needs). Concurrency limiting uses a plain
 * atomic counter incremented/decremented around job lock lifecycle.
 */
@Service
@RequiredArgsConstructor
public class RateLimitServiceImpl implements RateLimitService {

    private static final String THROUGHPUT_PREFIX = "ratelimit:throughput:";
    private static final String CONCURRENCY_PREFIX = "ratelimit:concurrency:";

    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public boolean tryAcquire(String bucketKey, double permitsPerSecond, int burstCapacity) {
        // Step 1: compute the current one-second window bucket key
        long windowSecond = System.currentTimeMillis() / 1000;
        String windowKey = THROUGHPUT_PREFIX + bucketKey + ":" + windowSecond;

        // Step 2: increment the counter for this window, creating it with TTL=2s if absent
        Long count = redisTemplate.opsForValue().increment(windowKey);
        if (count != null && count == 1L) {
            redisTemplate.expire(windowKey, Duration.ofSeconds(2));
        }

        // Step 3: allow the request only if the window count is within the configured rate (plus burst)
        long allowed = Math.max(1, Math.round(permitsPerSecond)) + burstCapacity;
        return count != null && count <= allowed;
    }

    @Override
    public long currentConcurrency(String concurrencyKey) {
        // Step 1: read the current in-flight counter, defaulting to zero
        Object value = redisTemplate.opsForValue().get(CONCURRENCY_PREFIX + concurrencyKey);
        return value == null ? 0L : Long.parseLong(Objects.toString(value));
    }

    @Override
    public void incrementConcurrency(String concurrencyKey) {
        // Step 1: atomically increment the in-flight counter
        redisTemplate.opsForValue().increment(CONCURRENCY_PREFIX + concurrencyKey);
    }

    @Override
    public void decrementConcurrency(String concurrencyKey) {
        // Step 1: atomically decrement, never letting the counter go negative
        Long result = redisTemplate.opsForValue().decrement(CONCURRENCY_PREFIX + concurrencyKey);
        if (result != null && result < 0) {
            redisTemplate.opsForValue().set(CONCURRENCY_PREFIX + concurrencyKey, 0L);
        }
    }
}
