package com.workflowplatform.sdk.worker.resilience;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Theo dõi trạng thái reconnect của vòng fetch và quyết định chờ bao lâu trước lần thử kế tiếp. */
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

  // --- Chuyển state ---

  /**
   * Ghi nhận 1 lần fetch (hoặc heartbeat) thành công. Nếu đang ở CONNECTING thì reset counter và
   * log phục hồi. Gọi từ vòng fetch/heartbeat sau mỗi response 2xx.
   */
  public void recordSuccess() {
    State previous = state.getAndSet(State.CONNECTED);
    int failures = consecutiveFailures.getAndSet(0);
    if (previous == State.CONNECTING && failures > 0) {
      LOG.info(
          "worker={} — connection to Platform restored after {} failure(s)", workerId, failures);
    }
  }

  /**
   * Ghi nhận 1 lần fetch hoặc heartbeat fail. Tăng counter fail liên tiếp và chuyển sang CONNECTING
   * ở lần fail đầu tiên.
   */
  public void recordFailure() {
    state.set(State.CONNECTING);
    int failures = consecutiveFailures.incrementAndGet();
    lastFailureAt.set(Instant.now());
    LOG.warn(
        "worker={} — Platform call failed (consecutive={}). Will back off.", workerId, failures);
  }

  // --- Truy vấn ---

  public State getState() {
    return state.get();
  }

  public int getConsecutiveFailures() {
    return consecutiveFailures.get();
  }

  /** Delay cần chờ trước lần thử kế tiếp dựa trên số fail hiện tại; ZERO nếu đang connected. */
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
