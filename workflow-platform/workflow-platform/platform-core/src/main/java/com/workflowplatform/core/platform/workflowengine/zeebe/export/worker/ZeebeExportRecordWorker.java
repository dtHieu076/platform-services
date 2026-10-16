package com.workflowplatform.core.platform.workflowengine.zeebe.export.worker;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.ProcessZeebeExportedRecordRequest;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.QueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.service.ProcessZeebeExportedRecordService;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ZeebeExportRecordWorker {

  private static final Logger log = LoggerFactory.getLogger(ZeebeExportRecordWorker.class);
  private static final int SUMMARY_LOG_EVERY_N_RECORDS = 500;
  private static final long SLOW_RECORD_THRESHOLD_MS = 200L;
  private static final long ONE_MB = 1024L * 1024L;

  private final QueuePort queuePort;
  private final ProcessZeebeExportedRecordService processService;
  private final AtomicLong processedCount = new AtomicLong();
  private final AtomicLong errorCount = new AtomicLong();
  private final AtomicLong totalProcessingNanos = new AtomicLong();

  private volatile boolean running;
  private Thread workerThread;

  public ZeebeExportRecordWorker(
      QueuePort queuePort, ProcessZeebeExportedRecordService processService) {
    this.queuePort = Objects.requireNonNull(queuePort, "queuePort");
    this.processService = Objects.requireNonNull(processService, "processService");
  }

  public long processedCount() {
    return processedCount.get();
  }

  /** Tổng số record xử lý lỗi từ lúc start worker. */
  public long errorCount() {
    return errorCount.get();
  }

  public void start() {
    if (running) {
      return;
    }
    running = true;
    workerThread = new Thread(this::loop, "zeebe-export-record-worker");
    workerThread.setDaemon(true);
    workerThread.start();
    log.info(
        "zeebe_export_worker_started thread={} queueBytes={}MB",
        workerThread.getName(),
        queuePort.currentBytes() / ONE_MB);
  }

  public void stop() {
    running = false;
    if (workerThread != null) {
      workerThread.interrupt();
    }
    log.info(
        "zeebe_export_worker_stop_requested processed={} errors={} queueBytes={}MB",
        processedCount.get(),
        errorCount.get(),
        queuePort.currentBytes() / ONE_MB);
  }

  private void loop() {
    log.info("zeebe_export_worker_loop_entered thread={}", Thread.currentThread().getName());

    while (running && !Thread.currentThread().isInterrupted()) {
      ZeebeExportedRecord record = null;
      try {
        record = queuePort.dequeue();
        if (record == null) {
          Thread.sleep(50L);
          continue;
        }

        long sequence = processedCount.get() + 1L;
        long startedAtNanos = System.nanoTime();

        processService.process(new ProcessZeebeExportedRecordRequest(record));

        long elapsedMs = (System.nanoTime() - startedAtNanos) / 1_000_000L;
        long processed = processedCount.incrementAndGet();
        totalProcessingNanos.addAndGet(System.nanoTime() - startedAtNanos);

        if (elapsedMs >= SLOW_RECORD_THRESHOLD_MS) {
          log.warn(
              "zeebe_export_worker_slow_record sequence={} valueType={} intent={}"
                  + " recordKey={} position={} elapsedMs={} thresholdMs={} queueBytes={}MB",
              processed,
              record.valueType(),
              record.intent(),
              record.key(),
              record.position(),
              elapsedMs,
              SLOW_RECORD_THRESHOLD_MS,
              queuePort.currentBytes() / ONE_MB);
        }

        if (processed % SUMMARY_LOG_EVERY_N_RECORDS == 0) {
          long errors = errorCount.get();
          long avgMs = processed == 0 ? 0L : totalProcessingNanos.get() / 1_000_000L / processed;
          log.info(
              "zeebe_export_worker_summary processed={} errors={} averageProcessingMs={}"
                  + " queueBytes={}MB capacityBytes={}MB",
              processed,
              errors,
              avgMs,
              queuePort.currentBytes() / ONE_MB,
              queuePort.capacityBytes() / ONE_MB);
        }
      } catch (InterruptedException exception) {
        Thread.currentThread().interrupt();
        log.info("zeebe_export_worker_interrupted processed={}", processedCount.get());
        break;
      } catch (RuntimeException exception) {
        long errors = errorCount.incrementAndGet();
        log.error(
            "zeebe_export_worker_record_failed valueType={} intent={} recordKey={} position={}"
                + " queueBytes={}MB totalErrors={} errorType={} errorMessage={}",
            record == null ? null : record.valueType(),
            record == null ? null : record.intent(),
            record == null ? null : record.key(),
            record == null ? null : record.position(),
            queuePort.currentBytes() / ONE_MB,
            errors,
            exception.getClass().getName(),
            exception.getMessage(),
            exception);

        try {
          Thread.sleep(100L);
        } catch (InterruptedException interrupted) {
          Thread.currentThread().interrupt();
          break;
        }
      }
    }

    log.info(
        "zeebe_export_worker_loop_exited processed={} errors={}",
        processedCount.get(),
        errorCount.get());
  }
}
