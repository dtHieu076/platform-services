package com.workflowplatform.sdk.transport.retry;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable configuration for the SDK's exponential-backoff retry
 * strategy (US-067). Consumed by {@code RetryExecutor} to decide how
 * many times to retry a transient failure and how long to wait between
 * attempts.
 *
 * <p>
 * Backoff formula:
 * 
 * <pre>
 *   base(attempt)   = min(initialBackoff * multiplier^(attempt-1), maxBackoff)
 *   actualDelay     = base * (1 + jitter * (random() * 2 - 1))
 * </pre>
 *
 * <p>
 * where {@code jitter} is a fraction in [0.0, 1.0]. A jitter of 0.2
 * means the actual delay for each retry is uniformly distributed in
 * {@code [0.8 * base, 1.2 * base]}. This spreads retries across service
 * instances so a mass reconnect (e.g. after a Platform restart) doesn't
 * hammer the backend all at once.
 *
 * <p>
 * Two pre-built policies cover most use cases:
 * <ul>
 * <li>{@link #defaultPolicy()} — 3 attempts, 500ms initial, x2, cap 30s;</li>
 * <li>{@link #noRetry()} — 1 attempt, no waiting; useful for fire-and-forget
 * endpoints that must not double-execute (e.g. bulk terminate).</li>
 * </ul>
 *
 * <p>
 * The set of retryable {@code errorCode}s ({@link #getRetryableErrorCodes()})
 * is used in addition to HTTP status heuristics — a 503 response is
 * always retryable regardless of code, but so is any response whose
 * error code appears in this set.
 */
public final class RetryPolicy {

    private final int maxAttempts;
    private final Duration initialBackoff;
    private final double multiplier;
    private final Duration maxBackoff;
    private final double jitter;
    private final Set<String> retryableErrorCodes;

    private RetryPolicy(Builder b) {
        if (b.maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1, got: " + b.maxAttempts);
        }
        if (b.initialBackoff == null || b.initialBackoff.isNegative()) {
            throw new IllegalArgumentException("initialBackoff must be non-negative");
        }
        if (b.maxBackoff == null || b.maxBackoff.isNegative()) {
            throw new IllegalArgumentException("maxBackoff must be non-negative");
        }
        if (b.multiplier < 1.0) {
            throw new IllegalArgumentException("multiplier must be >= 1.0, got: " + b.multiplier);
        }
        if (b.jitter < 0.0 || b.jitter > 1.0) {
            throw new IllegalArgumentException("jitter must be in [0.0, 1.0], got: " + b.jitter);
        }
        this.maxAttempts = b.maxAttempts;
        this.initialBackoff = b.initialBackoff;
        this.multiplier = b.multiplier;
        this.maxBackoff = b.maxBackoff;
        this.jitter = b.jitter;
        this.retryableErrorCodes = Set.copyOf(b.retryableErrorCodes);
    }

    // -----------------------------------------------------------------
    // Presets
    // -----------------------------------------------------------------

    /**
     * Default policy: 3 attempts, 500ms initial backoff, x2 multiplier,
     * 30s cap, 20% jitter. Retries on {@code ENGINE_UNAVAILABLE}.
     */
    public static RetryPolicy defaultPolicy() {
        return builder().build();
    }

    /** Single attempt, no retry. Use for non-idempotent endpoints. */
    public static RetryPolicy noRetry() {
        return builder().maxAttempts(1).build();
    }

    public static Builder builder() {
        return new Builder();
    }

    // -----------------------------------------------------------------
    // Backoff math
    // -----------------------------------------------------------------

    /**
     * Returns the base backoff to wait BEFORE the given attempt number
     * (1-indexed: attempt=1 means the initial call, attempt=2 means the
     * first retry, etc.). Does NOT include jitter — jitter is applied
     * by the executor at dispatch time.
     */
    public Duration baseBackoff(int attempt) {
        if (attempt <= 1) {
            return Duration.ZERO;
        }
        long baseMs = (long) (initialBackoff.toMillis() * Math.pow(multiplier, attempt - 2));
        long cappedMs = Math.min(baseMs, maxBackoff.toMillis());
        return Duration.ofMillis(Math.max(0L, cappedMs));
    }

    // -----------------------------------------------------------------
    // Getters
    // -----------------------------------------------------------------

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public Duration getInitialBackoff() {
        return initialBackoff;
    }

    public double getMultiplier() {
        return multiplier;
    }

    public Duration getMaxBackoff() {
        return maxBackoff;
    }

    public double getJitter() {
        return jitter;
    }

    public Set<String> getRetryableErrorCodes() {
        return retryableErrorCodes;
    }

    // -----------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------

    public static final class Builder {

        private int maxAttempts = 3;
        private Duration initialBackoff = Duration.ofMillis(500);
        private double multiplier = 2.0;
        private Duration maxBackoff = Duration.ofSeconds(30);
        private double jitter = 0.2;
        private Set<String> retryableErrorCodes = Set.of("ENGINE_UNAVAILABLE");

        private Builder() {
        }

        public Builder maxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
            return this;
        }

        public Builder initialBackoff(Duration initialBackoff) {
            this.initialBackoff = initialBackoff;
            return this;
        }

        public Builder multiplier(double multiplier) {
            this.multiplier = multiplier;
            return this;
        }

        public Builder maxBackoff(Duration maxBackoff) {
            this.maxBackoff = maxBackoff;
            return this;
        }

        public Builder jitter(double jitter) {
            this.jitter = jitter;
            return this;
        }

        public Builder retryableErrorCodes(Set<String> codes) {
            this.retryableErrorCodes = Objects.requireNonNull(codes, "codes must not be null");
            return this;
        }

        public RetryPolicy build() {
            return new RetryPolicy(this);
        }
    }
}