package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

/**
 * Không gian khóa trong RocksDB.
 *
 * <p>Mỗi valueType có column family riêng để:
 *
 * <ul>
 *   <li>Scan độc lập (query list process instances, không đọc job).
 *   <li>Compaction policy riêng (variable CF có thể cấu hình nén cao hơn).
 *   <li>Prefix bloom filter chính xác theo domain.
 * </ul>
 *
 * <p>CF {@code CHECKPOINT} là đặc biệt — nó chứa checkpoint sequence của từng vShard, được update
 * ATOMIC cùng state trong cùng WriteBatch.
 */
public enum KeySpace {
  PROCESS_INSTANCE("pi"),
  VARIABLE("var"),
  JOB("job"),
  INCIDENT("inc"),
  USER_TASK("ut"),
  ELEMENT_INSTANCE("ei"),
  CHECKPOINT("cp"),
  PROJECTION_PENDING("pending"),
  TIMELINE_PENDING("tl_pending");

  private final String cfName;

  KeySpace(String cfName) {
    this.cfName = cfName;
  }

  public String cfName() {
    return cfName;
  }
}
