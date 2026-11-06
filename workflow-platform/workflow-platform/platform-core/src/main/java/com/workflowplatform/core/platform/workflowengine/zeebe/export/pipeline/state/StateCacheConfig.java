package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.zeebe-export.pipeline.state-cache")
public record StateCacheConfig(
        Long maxSizeEntries, Long maxWeightBytes, Long ttlSeconds, Boolean recordStats) {

    /** Default mới — 50K entry, đủ cho batch size 100 × ~500 batch. */
    public static final long DEFAULT_MAX_SIZE_ENTRIES = 50_000L;

    /** Default mới — 64MB, an toàn cho JVM 2GB với 16 pShard (tổng 1GB cache). */
    public static final long DEFAULT_MAX_WEIGHT_BYTES = 64L * 1024 * 1024;

    public static final long DEFAULT_TTL_SECONDS = 600L;

    /** Sàn tối thiểu cho mỗi pShard — không cache dưới 8MB vì không có ý nghĩa. */
    public static final long MIN_WEIGHT_BYTES_PER_SHARD = 8L * 1024 * 1024;

    /** Sàn tối thiểu cho mỗi pShard — cache dưới 1000 entry là quá nhỏ. */
    public static final long MIN_SIZE_ENTRIES_PER_SHARD = 1_000L;

    public StateCacheConfig {
        if (maxSizeEntries == null || maxSizeEntries <= 0) {
            maxSizeEntries = DEFAULT_MAX_SIZE_ENTRIES;
        }
        if (maxWeightBytes == null || maxWeightBytes <= 0) {
            maxWeightBytes = DEFAULT_MAX_WEIGHT_BYTES;
        }
        if (ttlSeconds == null || ttlSeconds <= 0) {
            ttlSeconds = DEFAULT_TTL_SECONDS;
        }
        if (recordStats == null) {
            recordStats = Boolean.FALSE;
        }
    }

    public long maxWeightBytesPerShard(int totalShards) {
        if (totalShards <= 0) {
            return maxWeightBytes;
        }
        long perShard = maxWeightBytes / totalShards;
        return Math.max(MIN_WEIGHT_BYTES_PER_SHARD, perShard);
    }

    public long maxSizeEntriesPerShard(int totalShards) {
        if (totalShards <= 0) {
            return maxSizeEntries;
        }
        long perShard = maxSizeEntries / totalShards;
        return Math.max(MIN_SIZE_ENTRIES_PER_SHARD, perShard);
    }
}