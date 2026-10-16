package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure;

/**
 * Ném khi pipeline không thể nhận thêm record. Controller sẽ map thành HTTP 503 Service Unavailable
 * — Exporter framework của Zeebe sẽ tự retry.
 */
public class BackpressureRejectedException extends RuntimeException {

  private final long currentInflight;
  private final long maxInflight;
  private final long requested;

  public BackpressureRejectedException(long currentInflight, long maxInflight, long requested) {
    super(
        "Backpressure rejected: inflight="
            + currentInflight
            + " max="
            + maxInflight
            + " requested="
            + requested);
    this.currentInflight = currentInflight;
    this.maxInflight = maxInflight;
    this.requested = requested;
  }

  public long currentInflight() {
    return currentInflight;
  }

  public long maxInflight() {
    return maxInflight;
  }

  public long requested() {
    return requested;
  }
}
