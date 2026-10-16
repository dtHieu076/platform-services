package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Router xác định virtual shard của một record.
 *
 * <p>Routing key là {@code processInstanceKey} (ưu tiên) hoặc {@code recordKey} (fallback). Điều
 * này đảm bảo mọi record của cùng một process instance luôn vào cùng vShard, bảo toàn ordering
 * per-instance.
 *
 * <p><b>Bất biến:</b> hàm route phải là pure function của (record, V) — không phụ thuộc state
 * ngoài. Đây là điều kiện để reprocessing cho ra cùng kết quả.
 */
@Component
public class PartitionRouter {

  private final PartitionConfig config;

  public PartitionRouter(PartitionConfig config) {
    this.config = Objects.requireNonNull(config, "config");
  }

  /** Tính vShardId cho một record. */
  public int routeToVirtualShard(ZeebeExportedRecord record) {
    long routingKey = extractRoutingKey(record);
    return JumpConsistentHash.hash(routingKey, config.virtualShardCount());
  }

  /** Tính pShardId hiện tại cho một vShard, dựa trên physical shard count hiện hành. */
  public int routeToPhysicalShard(int vShardId, int physicalShardCount) {
    if (physicalShardCount <= 0) {
      throw new IllegalArgumentException("physicalShardCount must be positive");
    }
    return JumpConsistentHash.hash(vShardId, physicalShardCount);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  /**
   * Extract routing key — LUÔN ưu tiên processInstanceKey.
   *
   * <p><b>Bất biến:</b> mọi record của cùng một process instance (PROCESS_INSTANCE, JOB, VARIABLE,
   * INCIDENT, USER_TASK) PHẢI về cùng một vShard. Nếu JOB route theo jobKey còn PROCESS_INSTANCE
   * route theo processInstanceKey thì 2 record của cùng instance có thể rơi vào 2 vShard khác nhau
   * → handler của JOB lookup không thấy process instance → dead-letter / unresolved.
   */
  private long extractRoutingKey(ZeebeExportedRecord record) {
    Long pik = record.processInstanceKey();
    if (pik != null && pik > 0L) {
      return pik;
    }

    Long rk = record.key();
    if (rk != null && rk > 0L) {
      return rk;
    }

    // Bất biến: routing key phải là pure function của record.
    // Không dùng random — cùng record replay nhiều lần PHẢI vào cùng vShard,
    // nếu không dedup và ordering per-instance sẽ vỡ.
    //
    // Fallback cuối cùng dùng dedupKey (partition:position:key), vốn cũng là
    // pure function. Trường hợp này kỳ vọng không bao giờ xảy ra vì record
    // không có key nào đều đã bị lọc ở upstream (xem IngestService).
    return Math.abs((long) record.dedupKey().hashCode());
  }
}
