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

  public void recordHandlerBatch(String valueType, int count) {
    Timer timer =
        handlerLatency.computeIfAbsent(
            valueType,
            vt ->
                Timer.builder("zeebe.export.pipeline.handler.latency")
                    .tag("valueType", vt)
                    .publishPercentiles(0.5, 0.95, 0.99)
                    .register(registry));
    // Timer is recorded by the caller with the actual duration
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
}
