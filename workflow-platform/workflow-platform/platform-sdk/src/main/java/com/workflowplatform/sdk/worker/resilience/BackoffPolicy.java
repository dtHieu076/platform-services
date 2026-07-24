package com.workflowplatform.sdk.worker.resilience;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Immutable exponential backoff policy used by
 * {@link ReconnectStrategy} to space out fetch-loop retries when the
 * Platform is unreachable (US-067).
 *
 * <p>
 * Formula:
 * 
 * <pre>
 *   base(attempt) = min(initial * multiplier^(attempt-1), cap)
 *   delay         = base * (1 + jitter * (random() * 2 - 1))
 * </pre>
 *
 * <p>
 * Distinct from {@code transport.retry.RetryPolicy}: that policy
 * covers a single HTTP request's retry-in-place logic; this policy
 * covers the outer fetch-loop's reconnect cadence. The two are
 * intentionally decoupled — an HTTP request may fail without triggering
 * a reconnect (e.g. a validation error) and a reconnect may happen
 * without any single HTTP call having failed enough times to exhaust
 * the retry policy.
 */
public final class BackoffPolicy {

    private final Duration initial;
    private final double multiplier;
    private final Duration cap;
    private final double jitter;

    private BackoffPolicy(Builder b) {
        this.initial = Objects.requireNonNull(b.initial, "initial must not be null");
        this.multiplier = b.multiplier;
        this.cap = Objects.requireNonNull(b.cap, "cap must not be null");
        this.jitter = b.jitter;
        validate();
    }

    private void validate() {
        if (initial.isNegative() || initial.isZero()) {
            throw new IllegalArgumentException("initial must be positive");
        }
        if (multiplier < 1.0) {
            throw new IllegalArgumentException(
                    "multiplier must be >= 1.0, got: " + multiplier);
        }
        if (cap.compareTo(initial) < 0) {
            throw new IllegalArgumentException("cap must be >= initial");
        }
        if (jitter < 0.0 || jitter > 1.0) {
            throw new IllegalArgumentException(
                    "jitter must be in [0.0, 1.0], got: " + jitter);
        }
    }

    /**
     * Default policy for reconnect scenarios:
     * initial 1s, x2 multiplier, 30s cap, 20% jitter.
     */
    public static BackoffPolicy defaultPolicy() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    // -----------------------------------------------------------------
    // Computation
    // -----------------------------------------------------------------

    /**
     * Returns the base (jitter-free) delay for the given attempt number
     * (1-indexed).
     *
     * <p>
     * {@code attempt = 1} returns the initial backoff, not zero. The
     * caller is responsible for skipping backoff on the very first
     * connection attempt if desired.
     */
    public Duration baseDelay(int attempt) {
        if (attempt <= 0) {
            return Duration.ZERO;
        }
        long baseMs = (long) (initial.toMillis() * Math.pow(multiplier, attempt - 1));
        long cappedMs = Math.min(baseMs, cap.toMillis());
        return Duration.ofMillis(Math.max(0L, cappedMs));
    }

    /**
     * Returns the jittered delay to actually sleep before the given
     * attempt. Sampled from
     * {@code [base * (1 - jitter), base * (1 + jitter)]}.
     */
    public Duration nextDelay(int attempt) {
        Duration base = baseDelay(attempt);
        if (base.isZero() || jitter == 0.0) {
            return base;
        }
        double factor = 1.0 + jitter * (ThreadLocalRandom.current().nextDouble() * 2.0 - 1.0);
        long delayMs = Math.max(0L, (long) (base.toMillis() * factor));
        return Duration.ofMillis(delayMs);
    }

    // -----------------------------------------------------------------
    // Getters
    // -----------------------------------------------------------------

    public Duration getInitial() {
        return initial;
    }

    public double getMultiplier() {
        return multiplier;
    }

    public Duration getCap() {
        return cap;
    }

    public double getJitter() {
        return jitter;
    }

    // -----------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------

    public static final class Builder {

        private Duration initial = Duration.ofSeconds(1);
        private double multiplier = 2.0;
        private Duration cap = Duration.ofSeconds(30);
        private double jitter = 0.2;

        private Builder() {
        }

        public Builder initial(Duration v) {
            this.initial = v;
            return this;
        }

        public Builder multiplier(double v) {
            this.multiplier = v;
            return this;
        }

        public Builder cap(Duration v) {
            this.cap = v;
            return this;
        }

        public Builder jitter(double v) {
            this.jitter = v;
            return this;
        }

        public BackoffPolicy build() {
            return new BackoffPolicy(this);
        }
    }
}