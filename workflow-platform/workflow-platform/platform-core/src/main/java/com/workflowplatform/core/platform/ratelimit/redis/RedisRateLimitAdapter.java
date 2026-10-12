package com.workflowplatform.core.platform.ratelimit.redis;

import com.workflowplatform.core.shared.port.RateLimitPort;
import com.workflowplatform.core.shared.result.RateLimitDecision;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/**
 * Fixed-window rate limiter sử dụng Redis.
 * Count và TTL được xử lý nguyên tử trong Lua script.
 */
public final class RedisRateLimitAdapter implements RateLimitPort {

  private static final DefaultRedisScript<List> EVALUATE_SCRIPT =
      new DefaultRedisScript<>(
          "local count = redis.call('INCR', KEYS[1]); "
              + "if count == 1 then "
              + "redis.call('PEXPIRE', KEYS[1], ARGV[1]); "
              + "end; "
              + "local ttl = redis.call('PTTL', KEYS[1]); "
              + "return {count, ttl};",
          List.class);

  private final RedisTemplate<String, Object> redisTemplate;
  private final Clock clock;

  public RedisRateLimitAdapter(RedisTemplate<String, Object> redisTemplate) {
    this(redisTemplate, Clock.systemUTC());
  }

  public RedisRateLimitAdapter(
      RedisTemplate<String, Object> redisTemplate, Clock clock) {
    this.redisTemplate = Objects.requireNonNull(redisTemplate, "redisTemplate");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public RateLimitDecision evaluate(String key, long limit, Duration window) {
    String redisKey = RedisRateLimitKey.of(key);
    long requiredLimit = RateLimitPort.requireLimit(limit);
    Duration requiredWindow = RateLimitPort.requireWindow(window);
    long windowMillis = positiveMillis(requiredWindow);

    List<?> result =
        redisTemplate.execute(
            EVALUATE_SCRIPT, Collections.singletonList(redisKey), Long.toString(windowMillis));

    if (result == null || result.size() < 2) {
      throw new IllegalStateException("RATE_LIMIT_REDIS_RESULT_INVALID");
    }

    long count = number(result.get(0), "count");
    long ttlMillis = number(result.get(1), "ttlMillis");

    if (ttlMillis < 0) {
      throw new IllegalStateException("RATE_LIMIT_REDIS_TTL_INVALID");
    }

    Instant now = clock.instant();
    Instant resetAt = now.plusMillis(ttlMillis);

    if (count <= requiredLimit) {
      long remaining = Math.max(0L, requiredLimit - count);
      return RateLimitDecision.allowed(requiredLimit, remaining, resetAt);
    }

    return RateLimitDecision.denied(requiredLimit, resetAt, Duration.ofMillis(ttlMillis));
  }

  private long positiveMillis(Duration window) {
    long millis;
    try {
      millis = window.toMillis();
    } catch (ArithmeticException exception) {
      throw new IllegalArgumentException("RATE_LIMIT_WINDOW_TOO_LARGE", exception);
    }
    if (millis <= 0) {
      throw new IllegalArgumentException(
          "RATE_LIMIT_WINDOW_MUST_BE_AT_LEAST_ONE_MILLISECOND");
    }
    return millis;
  }

  private long number(Object value, String field) {
    if (value instanceof Number number) {
      return number.longValue();
    }
    throw new IllegalStateException(
        "RATE_LIMIT_REDIS_" + field.toUpperCase() + "_INVALID");
  }
}
