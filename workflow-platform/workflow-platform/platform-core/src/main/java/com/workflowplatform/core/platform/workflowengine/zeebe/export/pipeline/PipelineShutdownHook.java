package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch.BatchPipelineLifecycle;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.VirtualShard;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WriteAheadLog;
import jakarta.annotation.PreDestroy;

import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Đảm bảo tắt pipeline theo thứ tự đúng:
 *
 * <ol>
 *   <li>Dừng worker threads (ngừng nhận record mới).
 *   <li>Chờ batch hiện tại hoàn thành.
 *   <li>Force fsync WAL.
 *   <li>Đóng segment files.
 * </ol>
 */
@Component
@Order(0)
public class PipelineShutdownHook {

  private static final Logger LOG = LoggerFactory.getLogger(PipelineShutdownHook.class);
  private static final long DRAIN_TIMEOUT_SECONDS = 30L;

  private final BatchPipelineLifecycle lifecycle;
  private final WriteAheadLog wal;
  private final Map<Integer, VirtualShard> virtualShards;

  public PipelineShutdownHook(
      BatchPipelineLifecycle lifecycle,
      WriteAheadLog wal,
      Map<Integer, VirtualShard> virtualShards) {
    this.lifecycle = lifecycle;
    this.wal = wal;
    this.virtualShards = virtualShards;
  }

  @PreDestroy
  public void shutdown() {
    LOG.info("pipeline_shutdown_started");

    // 1. Force fsync WAL TRƯỚC để mọi record đã ACK đều durable
    try {
      wal.awaitDurable(wal.lastAppendedSequence());
      LOG.info(
          "pipeline_shutdown_wal_flushed lastSequence={} durableSequence={}",
          wal.lastAppendedSequence(),
          wal.lastDurableSequence());
    } catch (RuntimeException e) {
      LOG.warn("pipeline_shutdown_wal_flush_failed error={}", e.getMessage());
    }

    // 2. Đợi worker drain vShard queue
    long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(DRAIN_TIMEOUT_SECONDS);
    while (System.nanoTime() < deadlineNanos) {
      long remaining = totalVShardSize();
      if (remaining == 0) {
        LOG.info("pipeline_shutdown_vshards_drained");
        break;
      }
      LOG.info("pipeline_shutdown_draining remaining_records={}", remaining);
      try {
        TimeUnit.MILLISECONDS.sleep(200L);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        break;
      }
    }

    // 3. Stop workers (record còn lại vẫn nằm trong WAL → replay lần sau)
    lifecycle.stop();

    // 4. Force fsync lần cuối
    try {
      wal.awaitDurable(wal.lastAppendedSequence());
    } catch (RuntimeException e) {
      LOG.warn("pipeline_shutdown_final_flush_failed error={}", e.getMessage());
    }

    LOG.info("pipeline_shutdown_completed");
  }

  private long totalVShardSize() {
    return virtualShards.values().stream().mapToLong(VirtualShard::size).sum();
  }
}
