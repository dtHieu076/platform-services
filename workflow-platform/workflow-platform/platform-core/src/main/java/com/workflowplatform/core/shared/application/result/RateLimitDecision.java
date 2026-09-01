package com.workflowplatform.core.shared.application.result;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Immutable result of evaluating one request against a rate-limit window. */
public record RateLimitDecision(
        boolean allowed,
        long limit,
        long remaining,
        Instant resetAt,
        Duration retryAfter) {

    public RateLimitDecision {
        if (limit <= 0) {
            throw new IllegalArgumentException("RATE_LIMIT_MUST_BE_POSITIVE");
        }
        if (remaining < 0 || remaining > limit) {
            throw new IllegalArgumentException("RATE_LIMIT_REMAINING_OUT_OF_RANGE");
        }
        resetAt = Objects.requireNonNull(resetAt, "resetAt");
        retryAfter = Objects.requireNonNull(retryAfter, "retryAfter");
        if (retryAfter.isNegative()) {
            throw new IllegalArgumentException("RATE_LIMIT_RETRY_AFTER_MUST_NOT_BE_NEGATIVE");
        }
        if (allowed && !retryAfter.isZero()) {
            throw new IllegalArgumentException("ALLOWED_RATE_LIMIT_RETRY_AFTER_MUST_BE_ZERO");
        }
    }

    public static RateLimitDecision allowed(long limit, long remaining, Instant resetAt) {
        return new RateLimitDecision(true, limit, remaining, resetAt, Duration.ZERO);
    }

    public static RateLimitDecision denied(long limit, Instant resetAt, Duration retryAfter) {
        return new RateLimitDecision(false, limit, 0, resetAt, retryAfter);
    }
}
