package com.workflowplatform.core.jobgateway.session;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Throttle WS broadcast metrics cho mỗi worker — tối đa 1 event / N ms / worker.
 *
 * <p>Tránh flood WebSocket khi worker nhận nhiều job liên tiếp (VD: 100 jobs/s). FE cũng có thể tự
 * xử lý, nhưng throttle ở BE giúp giảm tải network + serialize cost.
 */
@Component
public final class WorkerMetricsThrottle {

  private final long minIntervalMs;
  private final ConcurrentMap<String, AtomicLong> lastEmitAt = new ConcurrentHashMap<>();

  public WorkerMetricsThrottle(
      @Value("${platform.worker-ws.metrics-throttle-ms:500}") long minIntervalMs) {
    this.minIntervalMs = Math.max(0L, minIntervalMs);
  }

  /**
   * @return true nếu được phép emit (đã cập nhật timestamp), false nếu bị throttle.
   */
  public boolean tryAcquire(String workerId) {
    if (workerId == null || workerId.isBlank()) {
      return false;
    }
    if (minIntervalMs == 0L) {
      return true;
    }
    long now = System.currentTimeMillis();
    AtomicLong last = lastEmitAt.computeIfAbsent(workerId, k -> new AtomicLong(0L));
    while (true) {
      long prev = last.get();
      if (now - prev < minIntervalMs) {
        return false;
      }
      if (last.compareAndSet(prev, now)) {
        return true;
      }
    }
  }

  /** Dọn entry khi worker bị remove khỏi registry (tránh leak). */
  public void forget(String workerId) {
    if (workerId != null) {
      lastEmitAt.remove(workerId);
    }
  }
}
