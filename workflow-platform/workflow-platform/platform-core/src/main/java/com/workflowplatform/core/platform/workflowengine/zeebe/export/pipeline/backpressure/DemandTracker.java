package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Theo dõi số record đang "inflight" — đã nhận từ Exporter nhưng chưa được checkpoint.
 *
 * <p>Thread-safe, dùng CAS để reserve và release.
 */
public final class DemandTracker {

  private final AtomicLong inflight = new AtomicLong(0L);
  private final AtomicLong totalAccepted = new AtomicLong(0L);
  private final AtomicLong totalRejected = new AtomicLong(0L);

  /**
   * Cố gắng reserve {@code count} slot.
   *
   * @return true nếu thành công.
   */
  public boolean tryReserve(long count, long max) {
    while (true) {
      long current = inflight.get();
      if (current + count > max) {
        totalRejected.incrementAndGet();
        return false;
      }
      if (inflight.compareAndSet(current, current + count)) {
        totalAccepted.addAndGet(count);
        return true;
      }
    }
  }

  public void release(long count) {
    inflight.addAndGet(-count);
  }

  public long currentInflight() {
    return inflight.get();
  }

  public long totalAccepted() {
    return totalAccepted.get();
  }

  public long totalRejected() {
    return totalRejected.get();
  }
}
