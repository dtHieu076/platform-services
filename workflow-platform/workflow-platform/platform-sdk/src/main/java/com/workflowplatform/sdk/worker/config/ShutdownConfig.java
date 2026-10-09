package com.workflowplatform.sdk.worker.config;

import java.time.Duration;
import java.util.Objects;

/**
 * Cấu hình graceful shutdown 3 phase: drainTimeout (25s), reportTimeout (3s), cleanupTimeout (2s).
 */
public final class ShutdownConfig {

  private final Duration drainTimeout;
  private final Duration reportTimeout;
  private final Duration cleanupTimeout;

  private ShutdownConfig(Builder b) {
    this.drainTimeout = Objects.requireNonNull(b.drainTimeout, "drainTimeout must not be null");
    this.reportTimeout = Objects.requireNonNull(b.reportTimeout, "reportTimeout must not be null");
    this.cleanupTimeout =
        Objects.requireNonNull(b.cleanupTimeout, "cleanupTimeout must not be null");
    validate();
  }

  private void validate() {
    if (drainTimeout.isNegative() || drainTimeout.isZero()) {
      throw new IllegalArgumentException("drainTimeout must be positive, got: " + drainTimeout);
    }
    if (reportTimeout.isNegative() || reportTimeout.isZero()) {
      throw new IllegalArgumentException("reportTimeout must be positive, got: " + reportTimeout);
    }
    if (cleanupTimeout.isNegative() || cleanupTimeout.isZero()) {
      throw new IllegalArgumentException("cleanupTimeout must be positive, got: " + cleanupTimeout);
    }
  }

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

    private Builder() {}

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
