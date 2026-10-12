package com.workflowplatform.core.platform.ratelimit.memory;

import com.workflowplatform.core.shared.port.RateLimitPort;
import com.workflowplatform.core.shared.result.RateLimitDecision;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Fixed-window rate limiter trong bộ nhớ JVM (đơn instance).
 */
public final class InMemoryRateLimitAdapter implements RateLimitPort {

  private final ConcurrentMap<String, WindowState> windows = new ConcurrentHashMap<>();
  private final Clock clock;

  public InMemoryRateLimitAdapter() {
    this(Clock.systemUTC());
  }

  public InMemoryRateLimitAdapter(Clock clock) {
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public RateLimitDecision evaluate(String key, long limit, Duration window) {
    String requiredKey = RateLimitPort.requireKey(key);
    long requiredLimit = RateLimitPort.requireLimit(limit);
    Duration requiredWindow = RateLimitPort.requireWindow(window);

    Instant now = clock.instant();
    AtomicReference<RateLimitDecision> decision = new AtomicReference<>();

    windows.compute(
        requiredKey,
        (ignored, current) -> {
          WindowState active = current;
          if (active == null || !active.resetAt().isAfter(now)) {
            active = new WindowState(0L, now.plus(requiredWindow));
          }

          long nextCount =
              active.count() == Long.MAX_VALUE ? Long.MAX_VALUE : active.count() + 1L;
          WindowState updated = new WindowState(nextCount, active.resetAt());

          long remaining = Math.max(0L, requiredLimit - nextCount);

          if (nextCount <= requiredLimit) {
            decision.set(
                RateLimitDecision.allowed(requiredLimit, remaining, updated.resetAt()));
          } else {
            Duration retryAfter = nonNegativeDuration(now, updated.resetAt());
            decision.set(
                RateLimitDecision.denied(requiredLimit, updated.resetAt(), retryAfter));
          }

          return updated;
        });

    return decision.get();
  }

  private Duration nonNegativeDuration(Instant now, Instant resetAt) {
    if (!resetAt.isAfter(now)) {
      return Duration.ZERO;
    }
    return Duration.between(now, resetAt);
  }

  private record WindowState(long count, Instant resetAt) {
    private WindowState {
      if (count < 0) {
        throw new IllegalArgumentException("RATE_LIMIT_COUNT_MUST_NOT_BE_NEGATIVE");
      }
      Objects.requireNonNull(resetAt, "resetAt");
    }
  }
}
