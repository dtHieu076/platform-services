package com.workflowplatform.core.jobgateway.session;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import org.springframework.stereotype.Component;

/**
 * Metrics cho luồng nhận job: Zeebe push → Core dispatch → SDK receive.
 *
 * <p><b>Metric vàng cần theo dõi:</b>
 *
 * <ul>
 *   <li>{@code jobgateway.jobs.dropped} — PHẢI LUÔN = 0. Nếu > 0 → có bug.
 *   <li>{@code jobgateway.queue.rejected} — số lần queue đầy. > 0 = capacity không đủ.
 *   <li>{@code jobgateway.queue.wait.latency} — p99 &lt; 1s là mục tiêu.
 * </ul>
 */
@Component
public class JobFlowMetrics {

  private final Counter jobsReceived;
  private final Counter jobsDispatched;
  private final Counter jobsQueued;
  private final Counter jobsDequeued;
  private final Counter jobsFailedExplicit;
  private final Counter jobsDropped;
  private final Counter queueRejected;
  private final Timer queueWaitLatency;

  public JobFlowMetrics(MeterRegistry registry) {
    this.jobsReceived =
        Counter.builder("jobgateway.jobs.received")
            .description("Số job nhận từ Zeebe stream")
            .register(registry);
    this.jobsDispatched =
        Counter.builder("jobgateway.jobs.dispatched")
            .description("Số job đã gửi xuống SDK worker")
            .register(registry);
    this.jobsQueued =
        Counter.builder("jobgateway.jobs.queued")
            .description("Số job đưa vào pending queue")
            .register(registry);
    this.jobsDequeued =
        Counter.builder("jobgateway.jobs.dequeued")
            .description("Số job lấy ra khỏi pending queue để dispatch")
            .register(registry);
    this.jobsFailedExplicit =
        Counter.builder("jobgateway.jobs.failed.explicit")
            .description("Số job fail explicit do queue full (backpressure)")
            .register(registry);
    this.jobsDropped =
        Counter.builder("jobgateway.jobs.dropped")
            .description("Số job bị bỏ rơi không thông báo cho Zeebe (phải = 0)")
            .register(registry);
    this.queueRejected =
        Counter.builder("jobgateway.queue.rejected")
            .description("Số lần offer vào queue bị từ chối do đầy")
            .register(registry);
    this.queueWaitLatency =
        Timer.builder("jobgateway.queue.wait.latency")
            .description("Thời gian job chờ trong pending queue")
            .register(registry);
  }

  public void recordReceived() {
    jobsReceived.increment();
  }

  public void recordDispatched() {
    jobsDispatched.increment();
  }

  public void recordQueued() {
    jobsQueued.increment();
  }

  public void recordDequeued() {
    jobsDequeued.increment();
  }

  public void recordFailedExplicit() {
    jobsFailedExplicit.increment();
  }

  public void recordDropped() {
    jobsDropped.increment();
  }

  public void recordQueueRejected() {
    queueRejected.increment();
  }

  public void recordQueueWait(Duration d) {
    if (d != null && !d.isNegative()) {
      queueWaitLatency.record(d);
    }
  }
}
