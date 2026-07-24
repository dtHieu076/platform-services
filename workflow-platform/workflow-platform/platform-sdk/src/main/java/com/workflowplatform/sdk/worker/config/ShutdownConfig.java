package com.workflowplatform.sdk.worker.config;

import java.time.Duration;
import java.util.Objects;

/**
 * Immutable configuration for the worker's graceful shutdown behavior
 * (US-066).
 *
 * <p>
 * Graceful shutdown proceeds in three timed phases; the values below
 * cap each one. See {@code GracefulShutdown} for the exact orchestration.
 *
 * <p>
 * <b>Field semantics:</b>
 * <ul>
 * <li><b>drainTimeout</b> — how long the shutdown waits for in-flight
 * jobs to finish naturally before force-failing them. In
 * Kubernetes deployments this must be smaller than
 * {@code terminationGracePeriodSeconds} minus a small buffer, so
 * the pod is not SIGKILL-ed mid-phase.</li>
 * <li><b>reportTimeout</b> — the deadline for the "force-fail
 * remaining jobs" phase; the SDK calls {@code fail()} on every
 * still-running job and waits at most this long for the calls to
 * complete.</li>
 * <li><b>cleanupTimeout</b> — the deadline for closing thread pools
 * and the heartbeat scheduler. Rarely needs tuning.</li>
 * </ul>
 */
public final class ShutdownConfig {

    private final Duration drainTimeout;
    private final Duration reportTimeout;
    private final Duration cleanupTimeout;

    private ShutdownConfig(Builder b) {
        this.drainTimeout = Objects.requireNonNull(b.drainTimeout, "drainTimeout must not be null");
        this.reportTimeout = Objects.requireNonNull(b.reportTimeout, "reportTimeout must not be null");
        this.cleanupTimeout = Objects.requireNonNull(b.cleanupTimeout, "cleanupTimeout must not be null");
        validate();
    }

    private void validate() {
        if (drainTimeout.isNegative() || drainTimeout.isZero()) {
            throw new IllegalArgumentException(
                    "drainTimeout must be positive, got: " + drainTimeout);
        }
        if (reportTimeout.isNegative() || reportTimeout.isZero()) {
            throw new IllegalArgumentException(
                    "reportTimeout must be positive, got: " + reportTimeout);
        }
        if (cleanupTimeout.isNegative() || cleanupTimeout.isZero()) {
            throw new IllegalArgumentException(
                    "cleanupTimeout must be positive, got: " + cleanupTimeout);
        }
    }

    /**
     * Reasonable defaults for most deployments: 25s drain, 3s report,
     * 2s cleanup — total ≤ 30s, safely under Kubernetes' default
     * {@code terminationGracePeriodSeconds=30}.
     */
    public static ShutdownConfig defaultConfig() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public Duration getDrainTimeout() {
        return drainTimeout;
    }

    public Duration getReportTimeout() {
        return reportTimeout;
    }

    public Duration getCleanupTimeout() {
        return cleanupTimeout;
    }

    /** Returns the total shutdown budget (sum of the three phases). */
    public Duration totalBudget() {
        return drainTimeout.plus(reportTimeout).plus(cleanupTimeout);
    }

    public static final class Builder {

        private Duration drainTimeout = Duration.ofSeconds(25);
        private Duration reportTimeout = Duration.ofSeconds(3);
        private Duration cleanupTimeout = Duration.ofSeconds(2);

        private Builder() {
        }

        public Builder drainTimeout(Duration v) {
            this.drainTimeout = v;
            return this;
        }

        public Builder reportTimeout(Duration v) {
            this.reportTimeout = v;
            return this;
        }

        public Builder cleanupTimeout(Duration v) {
            this.cleanupTimeout = v;
            return this;
        }

        public ShutdownConfig build() {
            return new ShutdownConfig(this);
        }
    }
}