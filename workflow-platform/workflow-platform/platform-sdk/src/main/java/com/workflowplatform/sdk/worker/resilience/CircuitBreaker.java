package com.workflowplatform.sdk.worker.resilience;

import com.workflowplatform.sdk.api.exception.CircuitOpenException;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Circuit breaker 3 state bảo vệ vòng fetch và heartbeat gọi Platform. */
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

  // --- Guard: gọi TRƯỚC mỗi attempt ---

  /**
   * Gọi ngay trước mỗi attempt. Throw {@link CircuitOpenException} khi circuit OPEN và chưa hết
   * recovery window; return bình thường khi được phép đi tiếp (CLOSED hoặc HALF_OPEN probe).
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
          "Circuit is OPEN for worker=" + workerId + "; next probe at " + retryAt,
          retryAt,
          failureCount.get());
    }
    // Hết recovery window → chuyển HALF_OPEN để cho 1 probe.
    if (state.compareAndSet(State.OPEN, State.HALF_OPEN)) {
      LOG.info("worker={} — circuit HALF_OPEN, permitting one probe", workerId);
    }
  }

  // --- Feedback: gọi SAU mỗi attempt ---

  /** Thành công: CLOSED thì reset counter; HALF_OPEN thì về CLOSED và reset hết state. */
  public void recordSuccess() {
    State current = state.get();
    if (current == State.CLOSED) {
      failureCount.set(0);
      return;
    }
    if (state.compareAndSet(State.HALF_OPEN, State.CLOSED)) {
      failureCount.set(0);
      openIterationCount.set(0);
      nextRetryAt.set(null);
      LOG.info("worker={} — circuit CLOSED (recovered)", workerId);
    }
  }

  /**
   * Thất bại: HALF_OPEN thì mở lại với window dài hơn; CLOSED thì tăng counter, đạt ngưỡng thì mở.
   */
  public void recordFailure() {
    State current = state.get();
    if (current == State.HALF_OPEN) {
      openCircuit();
      return;
    }
    if (current == State.CLOSED) {
      int failures = failureCount.incrementAndGet();
      if (failures >= failureThreshold) {
        openCircuit();
      }
    }
    // Nếu đang OPEN thì không làm gì — caller lẽ ra không được gọi attempt
    // (beforeAttempt đã throw rồi).
  }

  // --- Transition ---

  private void openCircuit() {
    int iteration = openIterationCount.incrementAndGet();
    Duration delay = computeRecoveryDelay(iteration);
    Instant next = Instant.now().plus(delay);
    state.set(State.OPEN);
    nextRetryAt.set(next);
    LOG.error(
        "worker={} — circuit OPEN (iteration={}, failures={}); next probe at {}",
        workerId,
        iteration,
        failureCount.get(),
        next);
  }

  private Duration computeRecoveryDelay(int iteration) {
    // iteration đánh từ 1: lần mở đầu dùng initialRecoveryDelay.
    long ms =
        (long) (initialRecoveryDelay.toMillis() * Math.pow(recoveryMultiplier, iteration - 1));
    long capped = Math.min(ms, maxRecoveryDelay.toMillis());
    return Duration.ofMillis(Math.max(0L, capped));
  }

  // --- Truy vấn ---

  public State getState() {
    return state.get();
  }

  public int getFailureCount() {
    return failureCount.get();
  }

  public Instant getNextRetryAt() {
    return nextRetryAt.get();
  }

  // --- Builder ---

  public static final class Builder {

    private int failureThreshold = 20;
    private Duration initialRecoveryDelay = Duration.ofSeconds(60);
    private Duration maxRecoveryDelay = Duration.ofSeconds(600);
    private double recoveryMultiplier = 2.0;
    private String workerId = "unknown";

    private Builder() {}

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
