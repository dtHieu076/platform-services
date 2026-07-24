package com.reportplatform.core.provider.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * Chính sách retry khi platform gọi pull callback tới provider.
 * Tất cả invariant enforce trong constructor.
 */
public record RetryPolicy(
        RetryBackoffStrategy strategy,
        int maxAttempts,
        long initialDelayMs,
        long maxDelayMs
) implements ValueObject {

    public RetryPolicy {
        Objects.requireNonNull(strategy, "strategy");
        if (maxAttempts <= 0 || maxAttempts > 20) {
            throw new IllegalArgumentException("maxAttempts must be in 1..20, got: " + maxAttempts);
        }
        if (initialDelayMs <= 0 || initialDelayMs > 60_000L) {
            throw new IllegalArgumentException("initialDelayMs must be in 1..60000ms");
        }
        if (maxDelayMs < initialDelayMs || maxDelayMs > 600_000L) {
            throw new IllegalArgumentException("maxDelayMs must be in [initialDelayMs..600000ms]");
        }
    }

    public static RetryPolicy defaults() {
        return new RetryPolicy(RetryBackoffStrategy.EXPONENTIAL, 3, 1000L, 30_000L);
    }

    /** Tính delay trước lần retry thứ {@code attempt} (attempt bắt đầu từ 1). */
    public long computeDelayMs(int attempt) {
        if (attempt < 1) throw new IllegalArgumentException("attempt >= 1");
        return switch (strategy) {
            case FIXED -> initialDelayMs;
            case EXPONENTIAL -> Math.min(initialDelayMs * (1L << (attempt - 1)), maxDelayMs);
        };
    }
}
