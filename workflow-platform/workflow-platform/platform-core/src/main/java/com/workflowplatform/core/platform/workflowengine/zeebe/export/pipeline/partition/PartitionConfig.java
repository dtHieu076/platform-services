package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.zeebe-export.pipeline.partition")
public record PartitionConfig(
        int virtualShardCount, int physicalShardCount, int queueCapacityPerVShard) {

    public static final int DEFAULT_VIRTUAL_SHARDS = 1024;
    public static final int DEFAULT_PHYSICAL_SHARDS = 16;
    public static final int DEFAULT_QUEUE_CAPACITY = 10_000;

    public PartitionConfig {
        // --- virtualShardCount ---
        if (virtualShardCount == 0) {
            virtualShardCount = DEFAULT_VIRTUAL_SHARDS;
        } else if (virtualShardCount < 0) {
            throw new IllegalArgumentException(
                    "virtualShardCount phải dương, hiện tại: " + virtualShardCount);
        }

        // --- physicalShardCount ---
        if (physicalShardCount == 0) {
            physicalShardCount = DEFAULT_PHYSICAL_SHARDS;
        } else if (physicalShardCount < 0) {
            throw new IllegalArgumentException(
                    "physicalShardCount phải dương, hiện tại: " + physicalShardCount);
        }
        if (physicalShardCount > virtualShardCount) {
            // Mỗi pShard cần ít nhất 1 vShard để consume — nhiều pShard hơn vShard là vô nghĩa.
            physicalShardCount = virtualShardCount;
        }

        // --- queueCapacityPerVShard ---
        if (queueCapacityPerVShard == 0) {
            queueCapacityPerVShard = DEFAULT_QUEUE_CAPACITY;
        } else if (queueCapacityPerVShard < 0) {
            throw new IllegalArgumentException(
                    "queueCapacityPerVShard phải dương, hiện tại: " + queueCapacityPerVShard);
        }
    }

    /** Tổng capacity queue trên toàn bộ vShard — dùng cho sizing memory. */
    public long totalQueueCapacity() {
        return (long) virtualShardCount * queueCapacityPerVShard;
    }
}