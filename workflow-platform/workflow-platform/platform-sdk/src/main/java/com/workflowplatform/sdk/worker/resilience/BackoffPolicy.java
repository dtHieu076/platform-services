package com.workflowplatform.sdk.worker.resilience;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Exponential backoff immutable dùng bởi {@link ReconnectStrategy} để giãn nhịp retry khi Platform
 * không kết nối được.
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
      throw new IllegalArgumentException("multiplier must be >= 1.0, got: " + multiplier);
    }
    if (cap.compareTo(initial) < 0) {
      throw new IllegalArgumentException("cap must be >= initial");
    }
    if (jitter < 0.0 || jitter > 1.0) {
      throw new IllegalArgumentException("jitter must be in [0.0, 1.0], got: " + jitter);
    }
  }

  // --- Preset ---

  /** Policy mặc định cho reconnect: initial 1s, nhân x2, cap 30s, jitter 20%. */
  public static BackoffPolicy defaultPolicy() {
    return builder().build();
  }

  public static Builder builder() {
    return new Builder();
  }

  // --- Tính toán ---

  /**
   * Trả delay gốc (chưa jitter) cho attempt thứ {@code attempt} (đánh số từ 1). attempt=1 trả về
   * initial, không phải zero. Caller muốn bỏ backoff ở lần kết nối đầu thì tự xử.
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
   * Trả delay đã áp jitter để sleep trước attempt đó. Lấy mẫu trong khoảng {@code [base * (1 -
   * jitter), base * (1 + jitter)]}.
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

  // --- Getter ---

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

  // --- Builder ---

  public static final class Builder {

    private Duration initial = Duration.ofSeconds(1);
    private double multiplier = 2.0;
    private Duration cap = Duration.ofSeconds(30);
    private double jitter = 0.2;

    private Builder() {}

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
