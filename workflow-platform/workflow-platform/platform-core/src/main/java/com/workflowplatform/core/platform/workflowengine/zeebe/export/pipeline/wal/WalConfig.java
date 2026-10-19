package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình WAL, đọc từ {@code platform.zeebe-export.pipeline.wal.*}.
 *
 * @param dir thư mục chứa segment files
 * @param segmentSizeMb kích thước tối đa mỗi segment (MB)
 * @param fsyncPolicy chính sách fsync
 * @param fsyncIntervalMs chu kỳ group-commit (chỉ dùng với {@code batch-Nms})
 * @param retentionHours số giờ giữ segment cũ trước khi xóa
 * @param recoveryScanTimeoutMs timeout khi scan segment lúc startup
 * @param maxOpenSegments số segment mmap đồng thời (LRU)
 */
@ConfigurationProperties(prefix = "platform.zeebe-export.pipeline.wal")
public record WalConfig(
    Path dir,
    int segmentSizeMb,
    String fsyncPolicy,
    long fsyncIntervalMs,
    int retentionHours,
    long recoveryScanTimeoutMs,
    int maxOpenSegments,
    Integer coalesceQueueCapacity,
    Integer coalesceMaxBatch,
    Long coalesceWindowMicros) {

  public WalConfig {
    if (dir == null) {
      dir = Path.of("./wal");
    }
    if (segmentSizeMb <= 0) {
      segmentSizeMb = 64;
    }
    if (fsyncPolicy == null || fsyncPolicy.isBlank()) {
      fsyncPolicy = "batch-5ms";
    }
    if (fsyncIntervalMs <= 0) {
      fsyncIntervalMs = 5;
    }
    if (retentionHours <= 0) {
      retentionHours = 72;
    }
    if (recoveryScanTimeoutMs <= 0) {
      recoveryScanTimeoutMs = 30_000L;
    }
    if (maxOpenSegments <= 0) {
      maxOpenSegments = 16;
    }
    if (coalesceQueueCapacity == null || coalesceQueueCapacity <= 0) coalesceQueueCapacity = 10_000;
    if (coalesceMaxBatch == null || coalesceMaxBatch <= 0) coalesceMaxBatch = 500;
    if (coalesceWindowMicros == null || coalesceWindowMicros <= 0) coalesceWindowMicros = 200L;
  }

  public long segmentSizeBytes() {
    return (long) segmentSizeMb * 1024L * 1024L;
  }

  public Duration retention() {
    return Duration.ofHours(retentionHours);
  }

  public Duration recoveryScanTimeout() {
    return Duration.ofMillis(recoveryScanTimeoutMs);
  }

  public FsyncPolicy resolveFsyncPolicy() {
    String p = fsyncPolicy.trim().toLowerCase();
    if (p.equals("always")) return FsyncPolicy.ALWAYS;
    if (p.equals("never")) return FsyncPolicy.NEVER;
    if (p.startsWith("batch-")) return FsyncPolicy.BATCH;
    return FsyncPolicy.BATCH;
  }

  public enum FsyncPolicy {
    /** Force sau mỗi append — HTTP request block đến khi fsync xong. */
    ALWAYS,
    /**
     * Group commit theo chu kỳ {@code fsyncIntervalMs}. HTTP request KHÔNG block. Trade-off: mất
     * tối đa {@code fsyncIntervalMs} record khi crash đột ngột. Record chưa fsync vẫn nằm trong OS
     * page cache — chỉ mất khi máy chết nguồn.
     */
    BATCH,
    /** Không bao giờ force — chỉ dùng cho test. */
    NEVER
  }
}
