package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

/**
 * Một entry bất biến trong Write-Ahead Log.
 *
 * <p>Đây là đơn vị durability nhỏ nhất của pipeline. Mọi record trước khi được xử lý đều phải tồn
 * tại dưới dạng WalEntry đã được fsync.
 */
public record WalEntry(
    long sequence,
    Instant timestamp,
    String valueType,
    String intent,
    Long processInstanceKey,
    Long recordKey,
    byte[] payload) {

  public WalEntry {
    Objects.requireNonNull(timestamp, "timestamp");
    Objects.requireNonNull(valueType, "valueType");
    Objects.requireNonNull(payload, "payload");
    if (sequence < 0L) {
      throw new IllegalArgumentException("sequence must be non-negative: " + sequence);
    }
    if (valueType.isBlank()) {
      throw new IllegalArgumentException("valueType must not be blank");
    }
    payload = Arrays.copyOf(payload, payload.length);
  }

  @Override
  public byte[] payload() {
    return Arrays.copyOf(payload, payload.length);
  }

  public int payloadSize() {
    return payload.length;
  }

  public boolean hasProcessInstanceKey() {
    return processInstanceKey != null && processInstanceKey > 0L;
  }

  public boolean hasRecordKey() {
    return recordKey != null && recordKey > 0L;
  }
}
