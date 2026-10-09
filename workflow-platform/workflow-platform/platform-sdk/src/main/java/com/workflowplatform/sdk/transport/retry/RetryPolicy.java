package com.workflowplatform.sdk.transport.retry;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;

/**
 * Config immutable cho retry: maxAttempts, initialBackoff, multiplier, maxBackoff, jitter,
 * retryableErrorCodes. Có sẵn preset defaultPolicy() và noRetry().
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

  // --- Preset ---

  /**
   * Policy mặc định: 3 lần thử, backoff đầu 500ms, nhân x2, cap 30s, jitter 20%. Retry khi gặp
   * {@code ENGINE_UNAVAILABLE}.
   */
  public static RetryPolicy defaultPolicy() {
    return builder().build();
  }

  /** Chỉ 1 lần thử, không retry. Dùng cho endpoint không idempotent. */
  public static RetryPolicy noRetry() {
    return builder().maxAttempts(1).build();
  }

  public static Builder builder() {
    return new Builder();
  }

  // --- Tính backoff ---

  /**
   * Trả backoff gốc cần chờ TRƯỚC lần thử thứ {@code attempt} (đánh số từ 1: attempt=1 là call đầu,
   * attempt=2 là retry đầu tiên...). KHÔNG gồm jitter — jitter do executor áp lúc dispatch.
   */
  public Duration baseBackoff(int attempt) {
    if (attempt <= 1) {
      return Duration.ZERO;
    }
    long baseMs = (long) (initialBackoff.toMillis() * Math.pow(multiplier, attempt - 2));
    long cappedMs = Math.min(baseMs, maxBackoff.toMillis());
    return Duration.ofMillis(Math.max(0L, cappedMs));
  }

  // --- Getter ---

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

  // --- Builder ---

  public static final class Builder {

    private int maxAttempts = 3;
    private Duration initialBackoff = Duration.ofMillis(500);
    private double multiplier = 2.0;
    private Duration maxBackoff = Duration.ofSeconds(30);
    private double jitter = 0.2;
    private Set<String> retryableErrorCodes = Set.of("ENGINE_UNAVAILABLE");

    private Builder() {}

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
