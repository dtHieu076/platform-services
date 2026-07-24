package com.workflowplatform.sdk.worker.resilience;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Tracks the current reconnect state of the fetch loop (US-067) and
 * decides how long to wait before the next attempt.
 *
 * <p>
 * Simple, non-circuit-breaker state machine:
 * <ul>
 * <li>{@link State#CONNECTED} — the last fetch returned normally
 * (even a 200 with zero jobs counts);</li>
 * <li>{@link State#CONNECTING} — one or more consecutive failures,
 * currently spacing out attempts with {@link BackoffPolicy}.</li>
 * </ul>
 *
 * <p>
 * An unrecoverable authentication failure ({@code PlatformAuthException})
 * is escalated to the caller — this class NEVER schedules a retry for
 * auth errors. The circuit breaker in {@link CircuitBreaker} sits above
 * this strategy and short-circuits fetches once failure levels indicate
 * the Platform is fully unavailable.
 *
 * <p>
 * Thread-safe: all state transitions are atomic.
 */
public final class ReconnectStrategy {

    private static final Logger LOG = LoggerFactory.getLogger(ReconnectStrategy.class);

    public enum State {
        CONNECTED,
        CONNECTING
    }

    private final BackoffPolicy backoff;
    private final String workerId;

    private final AtomicReference<State> state = new AtomicReference<>(State.CONNECTED);
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private final AtomicReference<Instant> lastFailureAt = new AtomicReference<>();

    public ReconnectStrategy(BackoffPolicy backoff, String workerId) {
        this.backoff = backoff;
        this.workerId = workerId;
    }

    // -----------------------------------------------------------------
    // State transitions
    // -----------------------------------------------------------------

    /**
     * Records a successful fetch (or heartbeat). If we were in
     * {@link State#CONNECTING}, resets the failure counter and logs the
     * recovery. Called from the fetch/heartbeat loops after every 2xx
     * response.
     */
    public void recordSuccess() {
        State previous = state.getAndSet(State.CONNECTED);
        int failures = consecutiveFailures.getAndSet(0);
        if (previous == State.CONNECTING && failures > 0) {
            LOG.info("worker={} — connection to Platform restored after {} failure(s)",
                    workerId, failures);
        }
    }

    /**
     * Records a failed fetch or heartbeat. Increments the consecutive
     * failure counter and moves us into {@link State#CONNECTING} on the
     * first failure.
     */
    public void recordFailure() {
        state.set(State.CONNECTING);
        int failures = consecutiveFailures.incrementAndGet();
        lastFailureAt.set(Instant.now());
        LOG.warn("worker={} — Platform call failed (consecutive={}). Will back off.",
                workerId, failures);
    }

    // -----------------------------------------------------------------
    // Query
    // -----------------------------------------------------------------

    public State getState() {
        return state.get();
    }

    public int getConsecutiveFailures() {
        return consecutiveFailures.get();
    }

    /**
     * Returns the delay to wait before the next attempt, based on the
     * current failure count. Returns {@link Duration#ZERO} when
     * connected.
     */
    public Duration nextBackoff() {
        int failures = consecutiveFailures.get();
        if (failures == 0) {
            return Duration.ZERO;
        }
        return backoff.nextDelay(failures);
    }

    public Instant getLastFailureAt() {
        return lastFailureAt.get();
    }
}