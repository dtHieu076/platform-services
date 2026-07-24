package com.workflowplatform.sdk.worker.resilience;

import com.workflowplatform.sdk.api.exception.CircuitOpenException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Three-state circuit breaker guarding fetch-loop and heartbeat calls
 * to the Platform (US-067).
 *
 * <p>
 * States:
 * <ul>
 * <li><b>CLOSED</b> — normal operation. Every failure increments a
 * counter; reaching the failure threshold opens the circuit.</li>
 * <li><b>OPEN</b> — every attempt is short-circuited with
 * {@link CircuitOpenException} until the recovery window elapses;
 * then the state moves to {@code HALF_OPEN} on the next check.</li>
 * <li><b>HALF_OPEN</b> — a single probe attempt is permitted. Its
 * success returns to {@code CLOSED}; its failure returns to
 * {@code OPEN} with a longer recovery window (up to the configured
 * cap).</li>
 * </ul>
 *
 * <p>
 * Recovery windows grow multiplicatively across consecutive opens,
 * so a Platform that is genuinely down doesn't get hit by a stampede of
 * probes every 60 seconds indefinitely.
 *
 * <p>
 * Thread-safe: the state pointer and the counters are atomic; each
 * transition is idempotent so concurrent callers race safely.
 */
public final class CircuitBreaker {

    private static final Logger LOG = LoggerFactory.getLogger(CircuitBreaker.class);

    public enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    private final int failureThreshold;
    private final Duration initialRecoveryDelay;
    private final Duration maxRecoveryDelay;
    private final double recoveryMultiplier;
    private final String workerId;

    private final AtomicReference<State> state = new AtomicReference<>(State.CLOSED);
    private final AtomicInteger failureCount = new AtomicInteger(0);
    private final AtomicInteger openIterationCount = new AtomicInteger(0);
    private final AtomicReference<Instant> nextRetryAt = new AtomicReference<>();

    private CircuitBreaker(Builder b) {
        this.failureThreshold = b.failureThreshold;
        this.initialRecoveryDelay = Objects.requireNonNull(b.initialRecoveryDelay);
        this.maxRecoveryDelay = Objects.requireNonNull(b.maxRecoveryDelay);
        this.recoveryMultiplier = b.recoveryMultiplier;
        this.workerId = Objects.requireNonNull(b.workerId);
        validate();
    }

    private void validate() {
        if (failureThreshold < 1) {
            throw new IllegalArgumentException("failureThreshold must be >= 1");
        }
        if (initialRecoveryDelay.isNegative() || initialRecoveryDelay.isZero()) {
            throw new IllegalArgumentException("initialRecoveryDelay must be positive");
        }
        if (maxRecoveryDelay.compareTo(initialRecoveryDelay) < 0) {
            throw new IllegalArgumentException("maxRecoveryDelay must be >= initialRecoveryDelay");
        }
        if (recoveryMultiplier < 1.0) {
            throw new IllegalArgumentException("recoveryMultiplier must be >= 1.0");
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    // -----------------------------------------------------------------
    // Guard: called BEFORE each attempt
    // -----------------------------------------------------------------

    /**
     * Called immediately before an attempt. Throws
     * {@link CircuitOpenException} when the circuit is OPEN and the
     * recovery window has not yet elapsed. Silently returns when the
     * caller may proceed (CLOSED or HALF_OPEN probe).
     */
    public void beforeAttempt() {
        State current = state.get();
        if (current != State.OPEN) {
            return;
        }
        Instant retryAt = nextRetryAt.get();
        Instant now = Instant.now();
        if (retryAt != null && now.isBefore(retryAt)) {
            throw new CircuitOpenException(
                    "Circuit is OPEN for worker=" + workerId
                            + "; next probe at " + retryAt,
                    retryAt,
                    failureCount.get());
        }
        // Recovery window elapsed → move to HALF_OPEN for a single probe.
        if (state.compareAndSet(State.OPEN, State.HALF_OPEN)) {
            LOG.info("worker={} — circuit HALF_OPEN, permitting one probe", workerId);
        }
    }

    // -----------------------------------------------------------------
    // Feedback: called AFTER each attempt
    // -----------------------------------------------------------------

    public void recordSuccess() {
        State current = state.get();
        if (current == State.CLOSED) {
            failureCount.set(0);
            return;
        }
        // HALF_OPEN success → back to CLOSED.
        if (state.compareAndSet(State.HALF_OPEN, State.CLOSED)) {
            failureCount.set(0);
            openIterationCount.set(0);
            nextRetryAt.set(null);
            LOG.info("worker={} — circuit CLOSED (recovered)", workerId);
        }
    }

    public void recordFailure() {
        State current = state.get();
        if (current == State.HALF_OPEN) {
            // Probe failed → back to OPEN with a longer window.
            openCircuit();
            return;
        }
        if (current == State.CLOSED) {
            int failures = failureCount.incrementAndGet();
            if (failures >= failureThreshold) {
                openCircuit();
            }
        }
        // If already OPEN, nothing to do — the caller shouldn't have
        // even attempted (beforeAttempt would have thrown).
    }

    // -----------------------------------------------------------------
    // Transitions
    // -----------------------------------------------------------------

    private void openCircuit() {
        int iteration = openIterationCount.incrementAndGet();
        Duration delay = computeRecoveryDelay(iteration);
        Instant next = Instant.now().plus(delay);
        state.set(State.OPEN);
        nextRetryAt.set(next);
        LOG.error("worker={} — circuit OPEN (iteration={}, failures={}); next probe at {}",
                workerId, iteration, failureCount.get(), next);
    }

    private Duration computeRecoveryDelay(int iteration) {
        // Iteration is 1-indexed: first open uses initialRecoveryDelay.
        long ms = (long) (initialRecoveryDelay.toMillis()
                * Math.pow(recoveryMultiplier, iteration - 1));
        long capped = Math.min(ms, maxRecoveryDelay.toMillis());
        return Duration.ofMillis(Math.max(0L, capped));
    }

    // -----------------------------------------------------------------
    // Query
    // -----------------------------------------------------------------

    public State getState() {
        return state.get();
    }

    public int getFailureCount() {
        return failureCount.get();
    }

    public Instant getNextRetryAt() {
        return nextRetryAt.get();
    }

    // -----------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------

    public static final class Builder {

        private int failureThreshold = 20;
        private Duration initialRecoveryDelay = Duration.ofSeconds(60);
        private Duration maxRecoveryDelay = Duration.ofSeconds(600);
        private double recoveryMultiplier = 2.0;
        private String workerId = "unknown";

        private Builder() {
        }

        public Builder failureThreshold(int v) {
            this.failureThreshold = v;
            return this;
        }

        public Builder initialRecoveryDelay(Duration v) {
            this.initialRecoveryDelay = v;
            return this;
        }

        public Builder maxRecoveryDelay(Duration v) {
            this.maxRecoveryDelay = v;
            return this;
        }

        public Builder recoveryMultiplier(double v) {
            this.recoveryMultiplier = v;
            return this;
        }

        public Builder workerId(String v) {
            this.workerId = v;
            return this;
        }

        public CircuitBreaker build() {
            return new CircuitBreaker(this);
        }
    }
}