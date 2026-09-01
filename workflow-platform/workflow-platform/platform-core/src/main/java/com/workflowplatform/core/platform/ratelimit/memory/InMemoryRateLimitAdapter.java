package com.workflowplatform.core.platform.ratelimit.memory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;

import com.workflowplatform.core.shared.application.port.out.RateLimitPort;
import com.workflowplatform.core.shared.application.result.RateLimitDecision;

/**
 * Fixed-window rate limiter trong bộ nhớ JVM (đơn instance).
 */
public final class InMemoryRateLimitAdapter implements RateLimitPort {

    // Lưu count và mốc reset theo rate-limit key
    private final ConcurrentMap<String, WindowState> windows = new ConcurrentHashMap<>();

    // Clock hỗ trợ test/mocking
    private final Clock clock;

    public InMemoryRateLimitAdapter() {
        this(Clock.systemUTC());
    }

    public InMemoryRateLimitAdapter(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public RateLimitDecision evaluate(
            String key,
            long limit,
            Duration window) {

        // Standardize input
        String requiredKey = RateLimitPort.requireKey(key);
        long requiredLimit = RateLimitPort.requireLimit(limit);
        Duration requiredWindow = RateLimitPort.requireWindow(window);

        Instant now = clock.instant();
        AtomicReference<RateLimitDecision> decision = new AtomicReference<>();

        // Cập nhật nguyên tử trạng thái của key
        windows.compute(requiredKey, (ignored, current) -> {
            WindowState active = current;

            // Khởi tạo cửa sổ mới nếu chưa có hoặc đã hết hạn
            if (active == null || !active.resetAt().isAfter(now)) {
                active = new WindowState(0L, now.plus(requiredWindow));
            }

            // Tăng count (chống tràn Long.MAX_VALUE)
            long nextCount = active.count() == Long.MAX_VALUE
                    ? Long.MAX_VALUE
                    : active.count() + 1L;

            // Giữ nguyên mốc resetAt cũ
            WindowState updated = new WindowState(nextCount, active.resetAt());

            long remaining = Math.max(0L, requiredLimit - nextCount);

            // Quyết định Cho phép / Từ chối
            if (nextCount <= requiredLimit) {
                decision.set(RateLimitDecision.allowed(
                        requiredLimit,
                        remaining,
                        updated.resetAt()
                ));
            } else {
                Duration retryAfter = nonNegativeDuration(now, updated.resetAt());
                decision.set(RateLimitDecision.denied(
                        requiredLimit,
                        updated.resetAt(),
                        retryAfter
                ));
            }

            return updated;
        });

        return decision.get();
    }

    /**
     * Tính khoảng thời gian từ now đến resetAt (không âm).
     */
    private Duration nonNegativeDuration(Instant now, Instant resetAt) {
        if (!resetAt.isAfter(now)) {
            return Duration.ZERO;
        }
        return Duration.between(now, resetAt);
    }

    /**
     * Trạng thái của một fixed window.
     */
    private record WindowState(long count, Instant resetAt) {
        private WindowState {
            if (count < 0) {
                throw new IllegalArgumentException("RATE_LIMIT_COUNT_MUST_NOT_BE_NEGATIVE");
            }
            Objects.requireNonNull(resetAt, "resetAt");
        }
    }
}