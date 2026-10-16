package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Điều phối resize số physical shard runtime.
 *
 * <p><b>Giao thức resize:</b>
 *
 * <ol>
 *   <li>Acquire write lock — chặn mọi consumer đọc assignment.
 *   <li>Signal "pause" — mọi pShard hoàn thành batch hiện tại rồi dừng.
 *   <li>Chờ tất cả batch hoàn thành (tối đa {@code drainTimeout}).
 *   <li>Tính assignment mới bằng Jump Consistent Hash.
 *   <li>Di chuyển vShard giữa các pShard (chỉ update reference — queue của vShard không di chuyển).
 *   <li>Signal "resume" — pShard bắt đầu lại vòng lặp consume.
 *   <li>Release lock.
 * </ol>
 *
 * <p><b>Thời gian pause:</b> xấp xỉ 1 batch = 20–100 ms.
 *
 * <p><b>Ordering:</b> Trong lúc pause, không record nào được apply. Sau khi resume, mỗi vShard vẫn
 * do đúng một pShard consume. Ordering per-vShard được giữ nguyên.
 */
@Component
public class ResizeCoordinator {

  private static final Logger LOG = LoggerFactory.getLogger(ResizeCoordinator.class);
  private static final Duration DEFAULT_DRAIN_TIMEOUT = Duration.ofSeconds(5);
  private static final long MIN_RESIZE_INTERVAL_MS = 10_000L;

  private final PartitionConfig config;
  private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock(true);
  private final AtomicReference<PartitionAssignment> currentAssignment;
  private final AtomicBoolean resizing = new AtomicBoolean(false);
  private final AtomicLongRef lastResizeAt = new AtomicLongRef(0L);
  private final ScheduledExecutorService scheduler;

  public ResizeCoordinator(PartitionConfig config) {
    this.config = Objects.requireNonNull(config, "config");
    this.currentAssignment =
        new AtomicReference<>(
            PartitionAssignment.build(config.virtualShardCount(), config.physicalShardCount()));
    this.scheduler =
        Executors.newSingleThreadScheduledExecutor(
            r -> {
              Thread t = new Thread(r, "partition-resize-coordinator");
              t.setDaemon(true);
              return t;
            });
  }

  @PreDestroy
  void shutdown() {
    scheduler.shutdownNow();
  }

  public PartitionAssignment currentAssignment() {
    return currentAssignment.get();
  }

  public ReentrantReadWriteLock.ReadLock readLock() {
    return lock.readLock();
  }

  /**
   * Đổi số physical shard. Chỉ swap assignment — việc pause/resume worker do {@code
   * BatchPipelineLifecycle} đảm nhiệm TRƯỚC khi gọi method này.
   */
  public PartitionAssignment resize(int newPhysicalShardCount) {

    if (newPhysicalShardCount <= 0 || newPhysicalShardCount > config.virtualShardCount()) {
      throw new IllegalArgumentException(
          "newPhysicalShardCount must be in (0, "
              + config.virtualShardCount()
              + "], got "
              + newPhysicalShardCount);
    }

    long now = System.currentTimeMillis();
    long lastResize = lastResizeAt.get();
    if (now - lastResize < MIN_RESIZE_INTERVAL_MS) {
      throw new IllegalStateException(
          "resize too frequent: last="
              + (now - lastResize)
              + "ms ago, min interval="
              + MIN_RESIZE_INTERVAL_MS
              + "ms");
    }

    if (!resizing.compareAndSet(false, true)) {
      throw new IllegalStateException("resize already in progress");
    }

    try {
      LOG.info("partition_resize_started newCount={}", newPhysicalShardCount);

      lock.writeLock().lock();
      try {
        PartitionAssignment old = currentAssignment.get();
        PartitionAssignment next =
            PartitionAssignment.build(config.virtualShardCount(), newPhysicalShardCount);

        Map<Integer, List<Integer>> movements = next.computeMovements(old);
        LOG.info(
            "partition_resize_movements fromCount={} toCount={} affectedPShards={}",
            old.physicalShardCount(),
            newPhysicalShardCount,
            movements.size());

        currentAssignment.set(next);
        lastResizeAt.set(System.currentTimeMillis());

        LOG.info("partition_resize_completed newCount={}", newPhysicalShardCount);
        return next;
      } finally {
        lock.writeLock().unlock();
      }
    } finally {
      resizing.set(false);
    }
  }

  public boolean isResizing() {
    return resizing.get();
  }

  /** Wrapper đơn giản cho AtomicLong — tránh import thêm. */
  private static final class AtomicLongRef {
    private volatile long value;

    AtomicLongRef(long initial) {
      this.value = initial;
    }

    long get() {
      return value;
    }

    void set(long v) {
      this.value = v;
    }
  }
}
