package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure.BackpressureGate;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionAssignment;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.ResizeCoordinator;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.VirtualShard;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Vòng lặp consume của một physical shard.
 *
 * <p><b>Vòng đời:</b>
 *
 * <ol>
 *   <li>Chạy trên một virtual thread.
 *   <li>Đọc assignment hiện tại để biết mình sở hữu những vShard nào.
 *   <li>Loop: poll batch từ các vShard → gọi {@link BatchProcessingService} → release backpressure
 *       slot.
 *   <li>Khi {@link ResizeCoordinator} yêu cầu pause, hoàn thành batch hiện tại rồi await resume
 *       signal.
 * </ol>
 *
 * <p><b>Stop condition:</b> {@link #stop()} set running=false; loop sẽ thoát sau batch tiếp theo.
 */
@RequiredArgsConstructor
public final class BatchPipeline implements Runnable {

  private static final Logger LOG = LoggerFactory.getLogger(BatchPipeline.class);
  private static final long IDLE_PARK_NANOS = 50_000_000L; // 50 ms

  private final int physicalShardId;

  private final @NonNull Map<Integer, VirtualShard> virtualShards;
  private final @NonNull ResizeCoordinator resizeCoordinator;
  private final @NonNull BatchProcessingService processingService;
  private final @NonNull BackpressureGate backpressureGate;
  private final @NonNull BatchConfig batchConfig;

  private final AtomicBoolean running = new AtomicBoolean(false);
  private final AtomicLong processedBatches = new AtomicLong();
  private final AtomicLong processedRecords = new AtomicLong();
  private final AtomicLong failedBatches = new AtomicLong();

  private volatile CountDownLatch pauseSignal;
  private volatile CountDownLatch resumeSignal;

  public int physicalShardId() {
    return physicalShardId;
  }

  public boolean isRunning() {
    return running.get();
  }

  public long processedBatches() {
    return processedBatches.get();
  }

  public long processedRecords() {
    return processedRecords.get();
  }

  public long failedBatches() {
    return failedBatches.get();
  }

  /**
   * Yêu cầu pipeline pause. Trả về latch mà pipeline sẽ count down khi hoàn thành batch hiện tại.
   */
  public CountDownLatch requestPause() {
    CountDownLatch pause = new CountDownLatch(1);
    this.pauseSignal = pause;
    return pause;
  }

  /**
   * Yêu cầu pipeline resume. Trả về latch mà pipeline sẽ count down sau khi nhận được resume signal
   * (không cần chờ, chỉ để caller biết).
   */
  public CountDownLatch requestResume(CountDownLatch resumeSignal) {
    this.resumeSignal = resumeSignal;
    return resumeSignal;
  }

  public void stop() {
    running.set(false);
  }

  // ============================================================
  // RUN
  // ============================================================

  @Override
  public void run() {
    if (!running.compareAndSet(false, true)) {
      return;
    }
    LOG.info("batch_pipeline_started pShardId={}", physicalShardId);

    try {
      while (running.get() && !Thread.currentThread().isInterrupted()) {
        // 1. Check pause signal
        CountDownLatch pause = this.pauseSignal;
        if (pause != null) {
          handlePause(pause);
          continue;
        }

        // 2. Get current assignment
        PartitionAssignment assignment = resizeCoordinator.currentAssignment();
        if (physicalShardId >= assignment.physicalShardCount()) {
          // pShard này không còn tồn tại sau resize — dừng
          LOG.info(
              "batch_pipeline_orphaned pShardId={} currentCount={}",
              physicalShardId,
              assignment.physicalShardCount());
          break;
        }

        List<Integer> ownedVShards = assignment.virtualShardsFor(physicalShardId);
        if (ownedVShards.isEmpty()) {
          LockSupport.parkNanos(IDLE_PARK_NANOS);
          continue;
        }

        // 3. Poll batch
        BatchAccumulator accumulator =
            new BatchAccumulator(resolveShards(ownedVShards), batchConfig);
        BatchContext context;
        long pollStartNanos = System.nanoTime();
        try {
          context = accumulator.pollBatchContext(physicalShardId);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          break;
        }
        long pollMs = (System.nanoTime() - pollStartNanos) / 1_000_000L;

        if (context == null || context.records().isEmpty()) continue;

        // M17 — poll đã có batch
        if (LOG.isDebugEnabled()) {
          LOG.debug(
              "batch_polled pShard={} recordCount={} seqRange=[{}..{}] vShardCount={}"
                  + " pollWaitMs={}",
              physicalShardId,
              context.recordCount(),
              context.firstSequence(),
              context.lastSequence(),
              context.sequenceToVShard().size(),
              pollMs);
        }

        try {
          processingService.processBatch(
              physicalShardId, context.records(), context.sequenceToVShard());
          processedBatches.incrementAndGet();
          processedRecords.addAndGet(context.recordCount());
          backpressureGate.release(context.recordCount());
        } catch (RuntimeException e) {
          failedBatches.incrementAndGet();
          backpressureGate.release(context.recordCount());
          LOG.error(
              "batch_pipeline_process_failed pShardId={} recordCount={} error={}",
              physicalShardId,
              context.recordCount(),
              e.getMessage(),
              e);

          long sleepMs = Math.min(1_000L, 50L * Math.min(20L, failedBatches.get()));
          try {
            Thread.sleep(sleepMs);
          } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            break;
          }
        }

        // 5. Log định kỳ
        long total = processedBatches.get();
        if (total > 0 && total % 1000 == 0) {
          LOG.info(
              "batch_pipeline_progress pShardId={} batches={} records={} failed={}",
              physicalShardId,
              total,
              processedRecords.get(),
              failedBatches.get());
        }
      }
    } finally {
      running.set(false);
      LOG.info(
          "batch_pipeline_stopped pShardId={} batches={} records={} failed={}",
          physicalShardId,
          processedBatches.get(),
          processedRecords.get(),
          failedBatches.get());
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private void handlePause(CountDownLatch pause) {
    LOG.info("batch_pipeline_pausing pShardId={}", physicalShardId);
    pause.countDown();

    CountDownLatch resume = this.resumeSignal;
    if (resume == null) {
      // Chưa có resume signal — chờ
      while (this.resumeSignal == null && running.get()) {
        LockSupport.parkNanos(1_000_000L); // 1 ms
      }
      resume = this.resumeSignal;
    }

    if (resume != null) {
      try {
        resume.await(30, TimeUnit.SECONDS);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }

    this.pauseSignal = null;
    this.resumeSignal = null;
    LOG.info("batch_pipeline_resumed pShardId={}", physicalShardId);
  }

  private List<VirtualShard> resolveShards(List<Integer> vShardIds) {
    List<VirtualShard> out = new ArrayList<>(vShardIds.size());
    for (Integer id : vShardIds) {
      VirtualShard vs = virtualShards.get(id);
      if (vs != null) {
        out.add(vs);
      }
    }
    return out;
  }
}
