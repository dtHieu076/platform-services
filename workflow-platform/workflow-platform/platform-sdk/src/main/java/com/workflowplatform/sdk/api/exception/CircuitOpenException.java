package com.workflowplatform.sdk.api.exception;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Thrown by the SDK's client-side circuit breaker (US-067) when a request
 * is short-circuited because the circuit is currently OPEN.
 *
 * <p>
 * This exception is generated <b>locally by the SDK</b>, not by the
 * Platform. It signals that recent requests have failed enough times to
 * trigger the circuit breaker; further requests are refused until the
 * recovery period elapses and the breaker transitions to HALF_OPEN.
 *
 * <p>
 * <b>Callers should NOT retry immediately.</b> Instead, respect
 * {@link #getRetryAfter()} to know when the SDK will attempt the next
 * probe request.
 */
public class CircuitOpenException extends PlatformException {

    private static final long serialVersionUID = 1L;

    /** Time when the circuit breaker will next attempt a probe request. */
    private final Instant retryAfter;

    /** Number of consecutive failures that opened the circuit. */
    private final int failureCount;

    public CircuitOpenException(String message, Instant retryAfter, int failureCount) {
        super(-1, "CIRCUIT_OPEN", message, List.of());
        this.retryAfter = Objects.requireNonNull(retryAfter, "retryAfter must not be null");
        this.failureCount = failureCount;
    }

    /** Returns the instant when the SDK will next probe the Platform. */
    public Instant getRetryAfter() {
        return retryAfter;
    }

    /** Returns the number of consecutive failures that opened the circuit. */
    public int getFailureCount() {
        return failureCount;
    }

    /**
     * Convenience: returns the remaining time until the next probe attempt.
     * Returns {@link Duration#ZERO} if the retry time is already in the past.
     */
    public Duration getRetryAfterDuration() {
        Duration remaining = Duration.between(Instant.now(), retryAfter);
        return remaining.isNegative() ? Duration.ZERO : remaining;
    }
}