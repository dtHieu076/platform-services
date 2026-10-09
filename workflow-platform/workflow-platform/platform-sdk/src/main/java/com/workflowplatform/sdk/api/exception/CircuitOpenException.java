package com.workflowplatform.sdk.api.exception;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Lỗi do circuit breaker phía client của SDK throw khi request bị short-circuit vì circuit đang
 * OPEN.
 *
 * <p>Exception này được sinh cục bộ bởi SDK, không phải từ Platform. Nó báo hiệu các request gần
 * đây đã fail đủ nhiều để mở circuit; mọi request tiếp theo bị từ chối cho đến khi hết thời gian
 * recovery và breaker chuyển sang HALF_OPEN.
 *
 * <p>Caller KHÔNG nên retry ngay. Thay vào đó, dùng {@link #getRetryAfter()} để biết khi nào SDK sẽ
 * thử probe lần kế tiếp.
 */
public class CircuitOpenException extends PlatformException {

  private static final long serialVersionUID = 1L;

  /** Thời điểm circuit breaker sẽ thử probe request kế tiếp. */
  private final Instant retryAfter;

  /** Số lần fail liên tiếp đã mở circuit. */
  private final int failureCount;

  public CircuitOpenException(String message, Instant retryAfter, int failureCount) {
    super(-1, "CIRCUIT_OPEN", message, List.of());
    this.retryAfter = Objects.requireNonNull(retryAfter, "retryAfter must not be null");
    this.failureCount = failureCount;
  }

  // --- Getter ---

  /** Thời điểm SDK sẽ probe Platform lần kế tiếp. */
  public Instant getRetryAfter() {
    return retryAfter;
  }

  /** Số lần fail liên tiếp đã mở circuit. */
  public int getFailureCount() {
    return failureCount;
  }

  /** Thời gian còn lại đến lần probe kế tiếp, ZERO nếu đã qua. */
  public Duration getRetryAfterDuration() {
    Duration remaining = Duration.between(Instant.now(), retryAfter);
    return remaining.isNegative() ? Duration.ZERO : remaining;
  }
}
