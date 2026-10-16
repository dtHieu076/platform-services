package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Cổng vào — kiểm tra backpressure trước khi append WAL.
 *
 * <p>Nếu inflight vượt ngưỡng:
 *
 * <ul>
 *   <li>REJECT: ném {@link BackpressureRejectedException} → controller trả 503.
 *   <li>BLOCK: chờ tối đa {@code blockTimeoutMs} để có slot, sau đó reject.
 * </ul>
 */
@Component
public class BackpressureGate {

  private static final Logger LOG = LoggerFactory.getLogger(BackpressureGate.class);

  private final BackpressureConfig config;
  private final DemandTracker tracker;

  public BackpressureGate(BackpressureConfig config) {
    this.config = config;
    this.tracker = new DemandTracker();
  }

  /**
   * Reserve slot cho {@code count} record. Trả về ngay nếu OK.
   *
   * @throws BackpressureRejectedException nếu không thể reserve.
   */
  public void acquire(long count) {
    if (count <= 0) return;

    long max = config.maxInflightRecords();

    if (tracker.tryReserve(count, max)) {
      return;
    }

    if (config.resolvePolicy() == BackpressureConfig.Policy.REJECT) {
      LOG.warn(
          "backpressure_rejected inflight={} max={} requested={}",
          tracker.currentInflight(),
          max,
          count);
      throw new BackpressureRejectedException(tracker.currentInflight(), max, count);
    }

    // BLOCK: chờ slot
    long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(config.blockTimeoutMs());
    while (System.nanoTime() < deadline) {
      LockSupport.parkNanos(1_000_000L); // 1 ms
      if (tracker.tryReserve(count, max)) {
        return;
      }
    }

    LOG.warn(
        "backpressure_block_timeout inflight={} max={} requested={} timeoutMs={}",
        tracker.currentInflight(),
        max,
        count,
        config.blockTimeoutMs());
    throw new BackpressureRejectedException(tracker.currentInflight(), max, count);
  }

  public void release(long count) {
    if (count > 0) {
      long before = tracker.currentInflight();
      tracker.release(count);
      long after = tracker.currentInflight();
      // Guard chống release âm (bug nếu có)
      if (after < 0) {
        LOG.error("backpressure_over_release before={} released={} after={}", before, count, after);
        tracker.release(-after); // reset về 0
      }
    }
  }

  public long currentInflight() {
    return tracker.currentInflight();
  }

  public long maxInflight() {
    return config.maxInflightRecords();
  }
}
