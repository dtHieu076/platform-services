package com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.worker;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.command.ProcessZeebeExportedRecordCommand;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in.ProcessZeebeExportedRecordUseCase;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportQueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ZeebeExportRecordWorker {

  private static final Logger LOG = LoggerFactory.getLogger(ZeebeExportRecordWorker.class);

  private static final int SUMMARY_LOG_EVERY_N_RECORDS = 500;
  private static final long SLOW_RECORD_THRESHOLD_MS = 200L;

  private final ZeebeExportQueuePort queuePort;
  private final ProcessZeebeExportedRecordUseCase processUseCase;
  private final AtomicLong processedCount = new AtomicLong();
  private final AtomicLong errorCount = new AtomicLong();
  private final AtomicLong totalProcessingNanos = new AtomicLong();

  private volatile boolean running;
  private Thread workerThread;

  public ZeebeExportRecordWorker(
      ZeebeExportQueuePort queuePort, ProcessZeebeExportedRecordUseCase processUseCase) {

    this.queuePort = Objects.requireNonNull(queuePort, "queuePort");
    this.processUseCase = Objects.requireNonNull(processUseCase, "processUseCase");
  }

  public void start() {
    if (running) {
      LOG.debug("zeebe_export_worker_start_skipped" + " reason=already_running");
      return;
    }

    running = true;

    workerThread = new Thread(this::loop, "zeebe-export-record-worker");

    workerThread.setDaemon(true);
    workerThread.start();

    LOG.info(
        "zeebe_export_worker_started thread={}" + " queueSize={}",
        workerThread.getName(),
        queuePort.size());
  }

  public void stop() {
    running = false;

    if (workerThread != null) {
      workerThread.interrupt();
    }

    LOG.info(
        "zeebe_export_worker_stop_requested" + " processed={} errors={} queueSize={}",
        processedCount.get(),
        errorCount.get(),
        queuePort.size());
  }

  private void loop() {
    LOG.info(
        "zeebe_export_worker_loop_entered" + " thread={} queueSize={}",
        Thread.currentThread().getName(),
        queuePort.size());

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

        RecordDiagnostic diagnostic = diagnostic(record);

        LOG.debug(
            "zeebe_export_worker_record_dequeued"
                + " sequence={} valueType={} intent={}"
                + " recordType={} recordKey={}"
                + " position={} partitionId={}"
                + " jobKey={} processInstanceKey={}"
                + " elementInstanceKey={} variableName={}"
                + " queueSizeAfterDequeue={}",
            sequence,
            diagnostic.valueType(),
            diagnostic.intent(),
            diagnostic.recordType(),
            diagnostic.recordKey(),
            diagnostic.position(),
            diagnostic.partitionId(),
            diagnostic.jobKey(),
            diagnostic.processInstanceKey(),
            diagnostic.elementInstanceKey(),
            diagnostic.variableName(),
            queuePort.size());

        processUseCase.execute(new ProcessZeebeExportedRecordCommand(record));

        long elapsedNanos = System.nanoTime() - startedAtNanos;

        long elapsedMs = elapsedNanos / 1_000_000L;

        long processed = processedCount.incrementAndGet();

        totalProcessingNanos.addAndGet(elapsedNanos);

        LOG.debug(
            "zeebe_export_worker_record_processed"
                + " sequence={} valueType={} intent={}"
                + " recordKey={} position={}"
                + " jobKey={} processInstanceKey={}"
                + " elapsedMs={} queueSize={}",
            processed,
            diagnostic.valueType(),
            diagnostic.intent(),
            diagnostic.recordKey(),
            diagnostic.position(),
            diagnostic.jobKey(),
            diagnostic.processInstanceKey(),
            elapsedMs,
            queuePort.size());

        if (elapsedMs >= SLOW_RECORD_THRESHOLD_MS) {
          LOG.warn(
              "zeebe_export_worker_slow_record"
                  + " sequence={} valueType={} intent={}"
                  + " recordKey={} position={}"
                  + " jobKey={} processInstanceKey={}"
                  + " elapsedMs={} thresholdMs={}"
                  + " queueSize={}",
              processed,
              diagnostic.valueType(),
              diagnostic.intent(),
              diagnostic.recordKey(),
              diagnostic.position(),
              diagnostic.jobKey(),
              diagnostic.processInstanceKey(),
              elapsedMs,
              SLOW_RECORD_THRESHOLD_MS,
              queuePort.size());
        }

        if (processed % SUMMARY_LOG_EVERY_N_RECORDS == 0) {

          long errors = errorCount.get();

          long averageProcessingMs =
              processed == 0 ? 0L : totalProcessingNanos.get() / 1_000_000L / processed;

          LOG.info(
              "zeebe_export_worker_summary"
                  + " processed={} errors={}"
                  + " averageProcessingMs={}"
                  + " queueSize={}",
              processed,
              errors,
              averageProcessingMs,
              queuePort.size());
        }
      } catch (InterruptedException exception) {
        Thread.currentThread().interrupt();

        LOG.info(
            "zeebe_export_worker_interrupted"
                + " running={} processed={}"
                + " errors={} queueSize={}",
            running,
            processedCount.get(),
            errorCount.get(),
            queuePort.size());

        break;
      } catch (RuntimeException exception) {
        long errors = errorCount.incrementAndGet();

        RecordDiagnostic diagnostic =
            record == null ? RecordDiagnostic.empty() : diagnostic(record);

        LOG.error(
            "zeebe_export_worker_record_failed"
                + " valueType={} intent={} recordType={}"
                + " recordKey={} position={} partitionId={}"
                + " jobKey={} processInstanceKey={}"
                + " elementInstanceKey={} variableName={}"
                + " queueSize={} totalErrors={}"
                + " errorType={} errorMessage={}",
            diagnostic.valueType(),
            diagnostic.intent(),
            diagnostic.recordType(),
            diagnostic.recordKey(),
            diagnostic.position(),
            diagnostic.partitionId(),
            diagnostic.jobKey(),
            diagnostic.processInstanceKey(),
            diagnostic.elementInstanceKey(),
            diagnostic.variableName(),
            queuePort.size(),
            errors,
            exception.getClass().getName(),
            exception.getMessage(),
            exception);

        try {
          Thread.sleep(100L);
        } catch (InterruptedException interruptedException) {
          Thread.currentThread().interrupt();
          break;
        }
      }
    }

    LOG.info(
        "zeebe_export_worker_loop_exited" + " processed={} errors={} queueSize={}",
        processedCount.get(),
        errorCount.get(),
        queuePort.size());
  }

  private static RecordDiagnostic diagnostic(ZeebeExportedRecord record) {

    JsonNode value = record.value();

    return new RecordDiagnostic(
        record.valueType() == null ? null : record.valueType().value(),
        record.intent() == null ? null : record.intent().value(),
        record.recordType() == null ? null : record.recordType().value(),
        record.key() == null ? null : record.key().value(),
        record.position() == null ? null : record.position().value(),
        record.partitionId() == null ? null : record.partitionId().value(),
        longValue(value, "jobKey"),
        longValue(value, "processInstanceKey"),
        longValue(value, "elementInstanceKey"),
        textValue(value, "name"));
  }

  private static Long longValue(JsonNode value, String field) {

    if (value == null
        || value.isMissingNode()
        || value.path(field).isMissingNode()
        || value.path(field).isNull()) {

      return null;
    }

    return value.path(field).asLong();
  }

  private static String textValue(JsonNode value, String field) {

    if (value == null
        || value.isMissingNode()
        || value.path(field).isMissingNode()
        || value.path(field).isNull()) {

      return null;
    }

    return value.path(field).asText(null);
  }

  private record RecordDiagnostic(
      String valueType,
      String intent,
      String recordType,
      Long recordKey,
      Long position,
      Integer partitionId,
      Long jobKey,
      Long processInstanceKey,
      Long elementInstanceKey,
      String variableName) {

    private static RecordDiagnostic empty() {
      return new RecordDiagnostic(null, null, null, null, null, null, null, null, null, null);
    }
  }
}
