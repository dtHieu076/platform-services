package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình partition layer.
 *
 * <p><b>virtualShardCount</b> — cố định. Đây là hệ số của hash function. Thay đổi giá trị này sẽ
 * rehash toàn bộ key, vi phạm ordering per-instance. Chỉ đổi khi chấp nhận downtime và xóa WAL.
 *
 * <p><b>physicalShardCount</b> — động. Có thể resize runtime qua {@code PipelineAdminController}.
 * Giá trị khởi điểm phải ≤ virtualShardCount.
 *
 * <p><b>queueCapacityPerVShard</b> — số record tối đa trong queue của mỗi vShard. Tổng memory tối
 * đa = V × capacity × avg_record_size.
 */
@ConfigurationProperties(prefix = "platform.zeebe-export.pipeline.partition")
public record PartitionConfig(
    int virtualShardCount, int physicalShardCount, int queueCapacityPerVShard) {

  public static final int DEFAULT_VIRTUAL_SHARDS = 1024;
  public static final int DEFAULT_PHYSICAL_SHARDS = 16;
  public static final int DEFAULT_QUEUE_CAPACITY = 10_000;

  public PartitionConfig {
    if (virtualShardCount <= 0) {
      virtualShardCount = DEFAULT_VIRTUAL_SHARDS;
    }
    if (physicalShardCount <= 0) {
      physicalShardCount = DEFAULT_PHYSICAL_SHARDS;
    }
    if (physicalShardCount > virtualShardCount) {
      // Không cho phép nhiều pShard hơn vShard — vô nghĩa vì mỗi pShard cần
      // ít nhất 1 vShard để consume.
      physicalShardCount = virtualShardCount;
    }
    if (queueCapacityPerVShard <= 0) {
      queueCapacityPerVShard = DEFAULT_QUEUE_CAPACITY;
    }
  }

  public long totalQueueCapacity() {
    return (long) virtualShardCount * queueCapacityPerVShard;
  }
}
