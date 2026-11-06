package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure.BackpressureGate;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionAssignment;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.ResizeCoordinator;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.VirtualShard;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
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
 *   <li>Khi {@link ResizeCoordinator} yêu cầu pause, hoàn thành batch hiện tại rồi block trên
 *       {@link #resumePermit} cho đến khi {@link #requestResume()} được gọi.
 * </ol>
 *
 * <p><b>Stop condition:</b> {@link #stop()} set running=false và release resume permit (nếu đang
 * pause); loop sẽ thoát sau batch tiếp theo.
 */
@RequiredArgsConstructor
public final class BatchPipeline implements Runnable {

    private static final Logger LOG = LoggerFactory.getLogger(BatchPipeline.class);
    private static final long IDLE_PARK_NANOS = 50_000_000L; // 50 ms
    private static final long PAUSE_MAX_WAIT_SECONDS = 30L;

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

    // ---- Pause/resume ----
    private volatile CountDownLatch pauseSignal;
    private final Semaphore resumePermit = new Semaphore(0);

    // ---- Accumulator cache — chỉ rebuild khi physicalShardCount đổi (resize) ----
    private volatile BatchAccumulator cachedAccumulator;
    private volatile int cachedPhysicalShardCount = -1;

    // ============================================================
    // QUERY
    // ============================================================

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
     * Yêu cầu pipeline pause. Trả về latch mà pipeline sẽ count down khi đã hoàn thành batch hiện tại
     * và bước vào trạng thái block trên {@link #resumePermit}.
     *
     * <p>Caller PHẢI await latch trước khi gọi {@link #requestResume()} để tránh race.
     */
    public CountDownLatch requestPause() {
        CountDownLatch pause = new CountDownLatch(1);
        this.pauseSignal = pause;
        return pause;
    }

    /**
     * Yêu cầu pipeline resume. Method thread-safe, có thể gọi trước khi pipeline thực sự pause —
     * permit sẽ được giữ lại và tiêu thụ ở lần {@code handlePause} kế tiếp.
     *
     * <p>Khác với thiết kế cũ: không có latch chia sẻ giữa caller và pipeline. Permit của
     * {@link Semaphore} đảm nhận việc này.
     */
    public void requestResume() {
        resumePermit.release();
    }

    public void stop() {
        running.set(false);
        // Wake pipeline nếu đang block trên resumePermit — tránh shutdown chậm
        resumePermit.release();
    }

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
                int currentPShardCount = assignment.physicalShardCount();
                if (physicalShardId >= currentPShardCount) {
                    // pShard này không còn tồn tại sau resize — dừng
                    LOG.info(
                            "batch_pipeline_orphaned pShardId={} currentCount={}",
                            physicalShardId,
                            currentPShardCount);
                    break;
                }

                List<Integer> ownedVShards = assignment.virtualShardsFor(physicalShardId);
                if (ownedVShards.isEmpty()) {
                    LockSupport.parkNanos(IDLE_PARK_NANOS);
                    continue;
                }

                // 3. Poll batch — accumulator cache: chỉ rebuild khi physicalShardCount đổi
                BatchAccumulator accumulator = this.cachedAccumulator;
                if (accumulator == null || this.cachedPhysicalShardCount != currentPShardCount) {
                    accumulator = new BatchAccumulator(resolveShards(ownedVShards), batchConfig);
                    this.cachedAccumulator = accumulator;
                    this.cachedPhysicalShardCount = currentPShardCount;
                    LOG.info(
                            "batch_pipeline_accumulator_rebuilt pShardId={} pShardCount={} vShardOwned={}",
                            physicalShardId,
                            currentPShardCount,
                            ownedVShards.size());
                }

                BatchContext context;
                long pollStartNanos = System.nanoTime();
                try {
                    context = accumulator.pollBatchContext(physicalShardId);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    LOG.info("batch_pipeline_interrupted pShardId={} phase=poll", physicalShardId);
                    break;
                }
                long pollMs = (System.nanoTime() - pollStartNanos) / 1_000_000L;

                if (context == null || context.records().isEmpty())
                    continue;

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

                // 4. Process batch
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
                            "batch_pipeline_process_failed pShardId={} recordCount={} seqRange=[{}..{}] error={}",
                            physicalShardId,
                            context.recordCount(),
                            context.firstSequence(),
                            context.lastSequence(),
                            e.getMessage(),
                            e);

                    long sleepMs = Math.min(1_000L, 50L * Math.min(20L, failedBatches.get()));
                    try {
                        Thread.sleep(sleepMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        LOG.info(
                                "batch_pipeline_interrupted pShardId={} phase=backoff", physicalShardId);
                        break;
                    }
                }

                // 5. Log định kỳ — cũng log sớm nếu có batch fail để phát hiện sự cố
                long total = processedBatches.get();
                long failed = failedBatches.get();
                if ((total > 0 && total % 1000 == 0) || (failed > 0 && failed % 10 == 0)) {
                    LOG.info(
                            "batch_pipeline_progress pShardId={} batches={} records={} failed={}",
                            physicalShardId,
                            total,
                            processedRecords.get(),
                            failed);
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

    /**
     * Xử lý pause: xác nhận với caller rồi block trên {@link #resumePermit} cho đến khi
     * {@link #requestResume()} được gọi (hoặc timeout 30s).
     */
    private void handlePause(CountDownLatch pause) {
        LOG.info("batch_pipeline_pausing pShardId={}", physicalShardId);

        // 1. Xác nhận đã pause → caller (BatchPipelineLifecycle) tiếp tục resize
        pause.countDown();

        // 2. Block trên Semaphore — park thật, wake ngay khi requestResume()/stop() gọi
        try {
            if (!resumePermit.tryAcquire(PAUSE_MAX_WAIT_SECONDS, TimeUnit.SECONDS)) {
                LOG.warn(
                        "batch_pipeline_pause_timeout pShardId={} timeoutSeconds={} — forcing resume",
                        physicalShardId,
                        PAUSE_MAX_WAIT_SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOG.info(
                    "batch_pipeline_interrupted pShardId={} phase=pause", physicalShardId);
        } finally {
            this.pauseSignal = null;
        }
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