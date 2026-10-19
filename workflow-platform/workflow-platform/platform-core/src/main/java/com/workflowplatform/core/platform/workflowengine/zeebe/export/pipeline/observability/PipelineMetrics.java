package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/**
 * Metrics cho pipeline: throughput, batch, dedup, handler, backpressure.
 *
 * <p><b>Metrics quan trọng:</b>
 *
 * <ul>
 *   <li>{@code zeebe.export.pipeline.batch.completed} — số batch đã commit.
 *   <li>{@code zeebe.export.pipeline.batch.records} — records / batch.
 *   <li>{@code zeebe.export.pipeline.dedup.hit.ratio} — tỉ lệ record trùng.
 *   <li>{@code zeebe.export.pipeline.backpressure.inflight} — gauge.
 *   <li>{@code zeebe.export.pipeline.handler.latency} — latency per handler.
 * </ul>
 */
@Component
public class PipelineMetrics {

  private final Counter batchCompleted;
  private final Counter batchFailed;
  private final Counter batchSkipped;
  private final DistributionSummary batchSize;
  private final Counter recordsReceived;
  private final Counter recordsProcessed;
  private final Counter recordsDeduped;
  private final Counter recordsDeadLettered;
  private final Timer batchLatency;
  private final ConcurrentMap<String, Timer> handlerLatency = new ConcurrentHashMap<>();
  private final MeterRegistry registry;

  private final Timer walAppendTimer;
  private final Timer walFsyncTimer;
  private final Timer vShardEnqueueTimer;
  private final Timer dedupCheckTimer;
  private final Timer handlerApplyTimer;
  private final Timer checkpointTimer;
  private final Timer coalescerWaitTimer;
  private final Timer coalescerSubmitTimer;

  public PipelineMetrics(MeterRegistry registry) {
    this.registry = registry;
    this.batchCompleted =
        Counter.builder("zeebe.export.pipeline.batch.completed")
            .description("Số batch đã xử lý thành công")
            .register(registry);
    this.batchFailed =
        Counter.builder("zeebe.export.pipeline.batch.failed")
            .description("Số batch thất bại")
            .register(registry);
    this.batchSkipped =
        Counter.builder("zeebe.export.pipeline.batch.skipped")
            .description("Số batch bị skip do dedup")
            .register(registry);
    this.batchSize =
        DistributionSummary.builder("zeebe.export.pipeline.batch.records")
            .description("Số record trong một batch")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);
    this.recordsReceived =
        Counter.builder("zeebe.export.pipeline.records.received")
            .description("Tổng record nhận từ Exporter")
            .register(registry);
    this.recordsProcessed =
        Counter.builder("zeebe.export.pipeline.records.processed")
            .description("Tổng record đã apply")
            .register(registry);
    this.recordsDeduped =
        Counter.builder("zeebe.export.pipeline.records.deduped")
            .description("Tổng record bị skip do dedup")
            .register(registry);
    this.recordsDeadLettered =
        Counter.builder("zeebe.export.pipeline.records.dead_lettered")
            .description("Tổng record bị đưa vào dead-letter")
            .register(registry);
    this.batchLatency =
        Timer.builder("zeebe.export.pipeline.batch.latency")
            .description("Latency của một batch từ accumulate tới commit")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);

    this.walAppendTimer =
        Timer.builder("zeebe.export.pipeline.phase.wal_append")
            .description("Thời gian MmapWriteAheadLog.append() giữ lock")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);

    this.walFsyncTimer =
        Timer.builder("zeebe.export.pipeline.phase.wal_fsync")
            .description("Thời gian awaitDurable() chờ fsync")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);

    this.vShardEnqueueTimer =
        Timer.builder("zeebe.export.pipeline.phase.vshard_enqueue")
            .description("Thời gian route + offer vShard")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);

    this.dedupCheckTimer =
        Timer.builder("zeebe.export.pipeline.phase.dedup_check")
            .description("Thời gian filterAlreadyProcessed")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);

    this.handlerApplyTimer =
        Timer.builder("zeebe.export.pipeline.phase.handler_apply")
            .description("Thời gian apply batch trong TX")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);

    this.checkpointTimer =
        Timer.builder("zeebe.export.pipeline.phase.checkpoint")
            .description("Thời gian advance checkpoint")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);

    this.coalescerWaitTimer =
        Timer.builder("zeebe.export.pipeline.phase.coalescer_wait")
            .description("Thời gian HTTP thread chờ coalescer (từ submit đến complete)")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);

    this.coalescerSubmitTimer =
        Timer.builder("zeebe.export.pipeline.phase.coalescer_submit")
            .description("Thời gian HTTP thread push vào coalescer queue (µs)")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);
  }

  public void recordReceived(int count) {
    recordsReceived.increment(count);
  }

  public void recordBatchCompleted(int totalRecords, int freshRecords, long elapsedNanos) {
    batchCompleted.increment();
    batchSize.record(totalRecords);
    recordsProcessed.increment(freshRecords);
    recordsDeduped.increment(totalRecords - freshRecords);
    batchLatency.record(elapsedNanos, TimeUnit.NANOSECONDS);
  }

  public void recordBatchFailed(int totalRecords) {
    batchFailed.increment();
  }

  public void recordBatchSkipped(int totalRecords) {
    batchSkipped.increment();
    recordsDeduped.increment(totalRecords);
  }

  public void recordDeadLetter(int count) {
    recordsDeadLettered.increment(count);
  }

  public Timer handlerTimer(String valueType) {
    return handlerLatency.computeIfAbsent(
        valueType,
        vt ->
            Timer.builder("zeebe.export.pipeline.handler.latency")
                .tag("valueType", vt)
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(registry));
  }

  public <T> T timeWalAppend(java.util.function.Supplier<T> action) {
    return walAppendTimer.record(action);
  }

  public <T> T timeWalFsync(java.util.function.Supplier<T> action) {
    return walFsyncTimer.record(action);
  }

  public <T> T timeVShardEnqueue(java.util.function.Supplier<T> action) {
    return vShardEnqueueTimer.record(action);
  }

  public <T> T timeDedupCheck(java.util.function.Supplier<T> action) {
    return dedupCheckTimer.record(action);
  }

  public <T> T timeHandlerApply(java.util.function.Supplier<T> action) {
    return handlerApplyTimer.record(action);
  }

  public <T> T timeCheckpoint(java.util.function.Supplier<T> action) {
    return checkpointTimer.record(action);
  }

  public <T> T timeCoalescerWait(java.util.function.Supplier<T> action) {
    return coalescerWaitTimer.record(action);
  }

  /**
   * Ghi nhận thời gian push payload vào coalescer queue.
   *
   * <p>Đây là thời gian HTTP thread thực sự block. Kỳ vọng &lt; 100 µs. Nếu vượt 1 ms → queue
   * capacity không đủ hoặc appender thread bị nghẽn.
   */
  public void recordCoalescerSubmit(long durationNanos) {
    coalescerSubmitTimer.record(durationNanos, TimeUnit.NANOSECONDS);
  }

  /**
   * Ghi nhận thời gian chờ fsync (chỉ có ý nghĩa khi policy = ALWAYS).
   *
   * <p>Với BATCH policy, method này không được gọi.
   */
  public void recordWalFsync(long durationNanos) {
    walFsyncTimer.record(durationNanos, TimeUnit.NANOSECONDS);
  }

  /**
   * Ghi nhận thời gian route + offer vào virtual shard queue.
   *
   * <p>Kỳ vọng &lt; 5 ms cho batch 100 record. Nếu vượt → có vShard queue đầy hoặc router chậm.
   */
  public void recordVShardEnqueue(long durationNanos) {
    vShardEnqueueTimer.record(durationNanos, TimeUnit.NANOSECONDS);
  }
}
