package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure.BackpressureGate;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionAssignment;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.ResizeCoordinator;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.VirtualShard;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Quản lý vòng đời của các {@link BatchPipeline}.
 *
 * <p><b>Trách nhiệm:</b>
 *
 * <ul>
 *   <li>Khởi động N virtual thread (một cho mỗi physical shard) khi app ready.
 *   <li>Cấp phát lại pShard khi resize.
 *   <li>Stop toàn bộ khi shutdown.
 * </ul>
 *
 * <p><b>Threading:</b> mỗi pipeline chạy trên virtual thread — chi phí chỉ vài KB, cho phép hàng
 * trăm pShard nếu cần.
 *
 * <p><b>Bean dependency:</b>
 *
 * <ul>
 *   <li>{@code Map<Integer, VirtualShard>} — được tạo bởi {@code WorkerConfig} (xem modify
 *       WorkerConfig trong Part 1).
 *   <li>{@link ResizeCoordinator} — được tạo bởi {@code PipelineConfig}.
 *   <li>{@link BatchProcessingService} — {@code @Service}.
 *   <li>{@link BackpressureGate} — {@code @Component}.
 *   <li>{@link BatchConfig} — được tạo bởi {@code PipelineConfig} hoặc {@code WorkerConfig}.
 * </ul>
 *
 * <p><b>Vòng đời:</b>
 *
 * <ol>
 *   <li>Spring gọi {@link #start()} sau khi tất cả dependency được inject.
 *   <li>{@code start()} spawn N virtual thread cho N physical shard.
 *   <li>{@link #resize(int)} có thể được gọi runtime qua {@code PipelineAdminController}.
 *   <li>Spring gọi {@link #stop()} khi shutdown, có grace period 10 giây.
 * </ol>
 */
@Component
public class BatchPipelineLifecycle {

  private static final Logger LOG = LoggerFactory.getLogger(BatchPipelineLifecycle.class);
  private static final long SHUTDOWN_GRACE_SECONDS = 10L;
  private static final long PAUSE_TIMEOUT_SECONDS = 5L;

  private final Map<Integer, VirtualShard> virtualShards;
  private final ResizeCoordinator resizeCoordinator;
  private final BatchProcessingService processingService;
  private final BackpressureGate backpressureGate;
  private final BatchConfig batchConfig;

  private final Map<Integer, BatchPipeline> pipelines = new ConcurrentHashMap<>();
  private final Map<Integer, Thread> workerThreads = new ConcurrentHashMap<>();
  private volatile boolean started = false;

  public BatchPipelineLifecycle(
      Map<Integer, VirtualShard> virtualShards,
      ResizeCoordinator resizeCoordinator,
      BatchProcessingService processingService,
      BackpressureGate backpressureGate,
      BatchConfig batchConfig) {
    this.virtualShards = Objects.requireNonNull(virtualShards, "virtualShards");
    this.resizeCoordinator = Objects.requireNonNull(resizeCoordinator, "resizeCoordinator");
    this.processingService = Objects.requireNonNull(processingService, "processingService");
    this.backpressureGate = Objects.requireNonNull(backpressureGate, "backpressureGate");
    this.batchConfig = Objects.requireNonNull(batchConfig, "batchConfig");
  }

  // ============================================================
  // LIFECYCLE
  // ============================================================

  @PostConstruct
  public void start() {
    if (started) {
      return;
    }
    started = true;

    PartitionAssignment assignment = resizeCoordinator.currentAssignment();
    int count = assignment.physicalShardCount();

    LOG.info(
        "batch_pipeline_lifecycle_starting physicalShardCount={} vShardCount={}",
        count,
        assignment.virtualShardCount());

    for (int p = 0; p < count; p++) {
      spawnPipeline(p);
    }

    LOG.info("batch_pipeline_lifecycle_started activePipelines={}", pipelines.size());
  }

  @PreDestroy
  public void stop() {
    if (!started) {
      return;
    }
    started = false;
    LOG.info("batch_pipeline_lifecycle_stopping activePipelines={}", pipelines.size());

    // 1. Signal tất cả pipeline dừng lại
    pipelines.values().forEach(BatchPipeline::stop);

    // 2. Chờ với grace period
    long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(SHUTDOWN_GRACE_SECONDS);
    for (Map.Entry<Integer, Thread> e : workerThreads.entrySet()) {
      Thread t = e.getValue();
      try {
        long remainingNanos = deadlineNanos - System.nanoTime();
        if (remainingNanos <= 0) {
          LOG.warn("batch_pipeline_shutdown_timeout pShardId={}", e.getKey());
          t.interrupt();
          continue;
        }
        t.join(TimeUnit.NANOSECONDS.toMillis(remainingNanos));
        if (t.isAlive()) {
          LOG.warn("batch_pipeline_thread_still_alive pShardId={} — interrupting", e.getKey());
          t.interrupt();
        }
      } catch (InterruptedException ie) {
        Thread.currentThread().interrupt();
        LOG.warn("batch_pipeline_shutdown_interrupted pShardId={}", e.getKey());
      }
    }

    pipelines.clear();
    workerThreads.clear();
    LOG.info("batch_pipeline_lifecycle_stopped");
  }

  // ============================================================
  // RESIZE
  // ============================================================

  /**
   * Yêu cầu pipeline layer resize lên {@code newCount} physical shard.
   *
   * <p><b>Các bước:</b>
   *
   * <ol>
   *   <li>Pause tất cả pipeline hiện tại (chờ batch hiện tại kết thúc).
   *   <li>Compute assignment mới qua {@link ResizeCoordinator}.
   *   <li>Dừng các pipeline vượt quá count mới.
   *   <li>Spawn thêm pipeline nếu count mới &gt; count cũ.
   *   <li>Resume các pipeline cũ với assignment mới.
   * </ol>
   *
   * <p><b>Bất biến:</b> ordering per-instance được giữ vì mỗi vShard vẫn chỉ do đúng một pShard
   * consume sau resize.
   */
  public ResizeOutcome resize(int newCount) {
    PartitionAssignment current = resizeCoordinator.currentAssignment();
    int oldCount = current.physicalShardCount();

    if (newCount == oldCount) {
      LOG.info("batch_pipeline_resize_noop count={}", newCount);
      return new ResizeOutcome(oldCount, newCount, 0, 0L);
    }

    LOG.info("batch_pipeline_resize_start oldCount={} newCount={}", oldCount, newCount);
    long startNanos = System.nanoTime();

    // 1. Pause tất cả pipeline hiện tại — chờ chúng xác nhận
    List<CountDownLatch> pauseLatches = new ArrayList<>();
    for (BatchPipeline p : pipelines.values()) {
      pauseLatches.add(p.requestPause());
    }

    boolean allPaused = true; // track
    for (CountDownLatch latch : pauseLatches) {
      try {
        if (!latch.await(PAUSE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
          allPaused = false;
          LOG.error("batch_pipeline_pause_timeout afterSeconds={}", PAUSE_TIMEOUT_SECONDS);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        allPaused = false;
        LOG.error("batch_pipeline_pause_interrupted");
      }
    }

    // ABORT nếu có pipeline chưa pause
    if (!allPaused) {
      LOG.error("batch_pipeline_resize_aborted reason=pause_timeout");
      CountDownLatch resumeLatch = new CountDownLatch(1);
      for (BatchPipeline p : pipelines.values()) {
        p.requestResume(resumeLatch);
      }
      resumeLatch.countDown();
      throw new IllegalStateException(
          "Resize aborted: không thể pause toàn bộ pipeline trong " + PAUSE_TIMEOUT_SECONDS + "s");
    }

    // 2. Swap assignment (không còn barrier giả)
    resizeCoordinator.resize(newCount);

    // 3. Stop các pipeline vượt quá newCount
    int stopped = 0;
    for (int p = newCount; p < oldCount; p++) {
      BatchPipeline old = pipelines.remove(p);
      if (old != null) {
        old.stop();
        Thread t = workerThreads.remove(p);
        if (t != null) {
          t.interrupt();
        }
        stopped++;
        LOG.info("batch_pipeline_stopped_after_resize pShardId={}", p);
      }
    }

    // 4. Spawn thêm pipeline nếu newCount > oldCount — ĐÂY LÀ BƯỚC ĐÃ BỊ THIẾU
    int spawned = 0;
    for (int p = oldCount; p < newCount; p++) {
      spawnPipeline(p);
      spawned++;
    }

    // 5. Resume các pipeline cũ — báo assignment đã đổi
    CountDownLatch resumeLatch = new CountDownLatch(1);
    for (BatchPipeline p : pipelines.values()) {
      p.requestResume(resumeLatch);
    }
    resumeLatch.countDown();

    long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
    LOG.info(
        "batch_pipeline_resize_completed oldCount={} newCount={} stopped={} spawned={}"
            + " elapsedMs={}",
        oldCount,
        newCount,
        stopped,
        spawned,
        elapsedMs);

    return new ResizeOutcome(oldCount, newCount, spawned, elapsedMs);
  }

  // ============================================================
  // QUERY
  // ============================================================

  public int activePipelineCount() {
    return pipelines.size();
  }

  public boolean isStarted() {
    return started;
  }

  /** Snapshot trạng thái tất cả pipeline — dùng cho AdminUI. */
  public List<PipelineStatus> status() {
    List<PipelineStatus> out = new ArrayList<>(pipelines.size());
    pipelines.forEach(
        (id, p) ->
            out.add(
                new PipelineStatus(
                    id,
                    p.isRunning(),
                    p.processedBatches(),
                    p.processedRecords(),
                    p.failedBatches())));
    return List.copyOf(out);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  /**
   * Spawn một pipeline mới trên virtual thread.
   *
   * <p>Method này idempotent: nếu pShard đã tồn tại, không làm gì.
   */
  private void spawnPipeline(int physicalShardId) {
    if (pipelines.containsKey(physicalShardId)) {
      return;
    }

    BatchPipeline pipeline =
        new BatchPipeline(
            physicalShardId,
            virtualShards,
            resizeCoordinator,
            processingService,
            backpressureGate,
            batchConfig);

    Thread t = Thread.ofVirtual().name("batch-pipeline-" + physicalShardId).unstarted(pipeline);

    pipelines.put(physicalShardId, pipeline);
    workerThreads.put(physicalShardId, t);
    t.start();

    LOG.info("batch_pipeline_spawned pShardId={} thread={}", physicalShardId, t.getName());
  }

  // ============================================================
  // RESULT TYPES
  // ============================================================

  /**
   * Kết quả của một lần resize.
   *
   * @param oldCount số physical shard trước resize
   * @param newCount số physical shard sau resize
   * @param spawned số pipeline mới được spawn
   * @param elapsedMs thời gian thực hiện (ms)
   */
  public record ResizeOutcome(int oldCount, int newCount, int spawned, long elapsedMs) {}

  /** Trạng thái runtime của một pipeline. */
  public record PipelineStatus(
      int physicalShardId,
      boolean running,
      long processedBatches,
      long processedRecords,
      long failedBatches) {}
}
