package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình backpressure cho pipeline ingest.
 *
 * Trước khi nhận trách nhiệm ghi WAL, mỗi batch record phải
 * {@code acquire(acceptedCount)}. Số record đang "inflight" (đã nhận, chưa được checkpoint)
 * không được vượt {@link #maxInflightRecords}.
 */
@ConfigurationProperties(prefix = "platform.zeebe-export.pipeline.backpressure")
public record BackpressureConfig(
        long maxInflightRecords,
        Policy rejectPolicy,
        long blockTimeoutMs) {

    /** ~50 giây ở throughput 1000 rec/s — đủ buffer cho burst ngắn. */
    public static final long DEFAULT_MAX_INFLIGHT = 50_000L;

    /** Ngắn để không block HTTP thread quá lâu — Exporter sẽ retry. */
    public static final long DEFAULT_BLOCK_TIMEOUT_MS = 1_000L;

    public BackpressureConfig {
        // --- maxInflightRecords ---
        if (maxInflightRecords == 0L) {
            maxInflightRecords = DEFAULT_MAX_INFLIGHT;
        } else if (maxInflightRecords < 0L) {
            throw new IllegalArgumentException(
                    "maxInflightRecords phải dương, hiện tại: " + maxInflightRecords);
        }

        // --- rejectPolicy ---
        if (rejectPolicy == null) {
            rejectPolicy = Policy.REJECT;
        }

        // --- blockTimeoutMs ---
        if (blockTimeoutMs == 0L) {
            blockTimeoutMs = DEFAULT_BLOCK_TIMEOUT_MS;
        } else if (blockTimeoutMs < 0L) {
            throw new IllegalArgumentException(
                    "blockTimeoutMs phải không âm, hiện tại: " + blockTimeoutMs);
        }
    }

    public enum Policy {
        REJECT,
        BLOCK
    }
}