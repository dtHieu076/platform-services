package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection;

/**
 * Entry trong CF TIMELINE_PENDING — sẽ được TimelineWorker drain và INSERT vào bảng
 * process_instance_timeline_events.
 *
 * <p>Payload JSON chứa toàn bộ field cần thiết (đã serialize sẵn từ reducer), tránh phải lookup lại
 * RocksDB trong worker.
 */
public record TimelinePendingEntry(long sequence, long processInstanceIdHash, String payloadJson) {

  public TimelinePendingEntry {
    if (sequence <= 0L) throw new IllegalArgumentException("sequence must be positive");
    if (payloadJson == null || payloadJson.isBlank()) {
      throw new IllegalArgumentException("payloadJson must not be blank");
    }
  }
}
