package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;

/**
 * Entry trong column family PROJECTION_PENDING.
 *
 * <p><b>Composite key:</b> {@code [8-byte sequence][8-byte entityKey]}. Nhờ đó <b>một record Zeebe
 * có thể sinh nhiều pending entry</b> cho các entity khác nhau (ví dụ 1 record {@code
 * PROCESS_INSTANCE} của element sinh 2 pending: 1 cho process instance + 1 cho element).
 *
 * <p><b>Ordering:</b> scan CF trả về theo thứ tự composite key (BIG_ENDIAN) → luôn theo sequence
 * trước, sau đó theo entityKey. Với Zeebe, {@code piKey < elementKey} (child key lớn hơn parent
 * key), nên trong cùng 1 sequence, PROCESS_INSTANCE được project trước ELEMENT_INSTANCE — đảm bảo
 * FK {@code element_instance_projection.process_instance_id → process_instance_projection.id} không
 * bị vi phạm.
 */
public record ProjectionPendingEntry(long sequence, String valueType, long entityKey) {

  public ProjectionPendingEntry {
    Objects.requireNonNull(valueType, "valueType");
    if (sequence <= 0L) {
      throw new IllegalArgumentException("sequence must be positive: " + sequence);
    }
    if (entityKey <= 0L) {
      throw new IllegalArgumentException("entityKey must be positive: " + entityKey);
    }
  }

  /**
   * Composite RocksDB key: {@code [8-byte sequence][8-byte entityKey]}, big-endian. Xem class-level
   * javadoc để hiểu tại sao cần composite thay vì chỉ sequence.
   */
  public byte[] compositeKey() {
    return ByteBuffer.allocate(16)
        .order(ByteOrder.BIG_ENDIAN)
        .putLong(sequence)
        .putLong(entityKey)
        .array();
  }
}
