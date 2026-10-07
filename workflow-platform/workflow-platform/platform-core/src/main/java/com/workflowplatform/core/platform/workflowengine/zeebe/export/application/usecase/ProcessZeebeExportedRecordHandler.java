package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.usecase;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.command.ProcessZeebeExportedRecordCommand;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in.ProcessZeebeExportedRecordUseCase;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDeadLetterPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDispatcherPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeDispatchResult;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy.ZeebeExportRecordTypePolicy;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ProcessZeebeExportedRecordHandler implements ProcessZeebeExportedRecordUseCase {

  private static final Logger LOG =
      LoggerFactory.getLogger(ProcessZeebeExportedRecordHandler.class);

  private final ZeebeExportRecordTypePolicy recordTypePolicy;
  private final ZeebeExportDedupPort dedupPort;
  private final ZeebeExportDispatcherPort dispatcher;
  private final ZeebeExportDeadLetterPort deadLetter;

  public ProcessZeebeExportedRecordHandler(
      ZeebeExportRecordTypePolicy recordTypePolicy,
      ZeebeExportDedupPort dedupPort,
      ZeebeExportDispatcherPort dispatcher,
      ZeebeExportDeadLetterPort deadLetter) {

    this.recordTypePolicy = Objects.requireNonNull(recordTypePolicy, "recordTypePolicy");
    this.dedupPort = Objects.requireNonNull(dedupPort, "dedupPort");
    this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
    this.deadLetter = Objects.requireNonNull(deadLetter, "deadLetter");
  }

  @Override
  public ZeebeDispatchResult execute(ProcessZeebeExportedRecordCommand command) {

    Objects.requireNonNull(command, "command");

    ZeebeExportedRecord record = Objects.requireNonNull(command.record(), "command.record");

    long startedAtNanos = System.nanoTime();

    RecordDiagnostic diagnostic = diagnostic(record);

    LOG.debug(
        "zeebe_export_record_processing_started"
            + " valueType={} intent={} recordType={}"
            + " recordKey={} position={} partitionId={}"
            + " jobKey={} processInstanceKey={}"
            + " elementInstanceKey={} variableName={}",
        diagnostic.valueType(),
        diagnostic.intent(),
        diagnostic.recordType(),
        diagnostic.recordKey(),
        diagnostic.position(),
        diagnostic.partitionId(),
        diagnostic.jobKey(),
        diagnostic.processInstanceKey(),
        diagnostic.elementInstanceKey(),
        diagnostic.variableName());

    if (!recordTypePolicy.processable(record)) {
      LOG.debug(
          "zeebe_export_record_skipped"
              + " reason=record_type_not_processable"
              + " valueType={} intent={} recordType={}"
              + " recordKey={} position={} partitionId={}"
              + " jobKey={} processInstanceKey={}"
              + " elapsedMs={}",
          diagnostic.valueType(),
          diagnostic.intent(),
          diagnostic.recordType(),
          diagnostic.recordKey(),
          diagnostic.position(),
          diagnostic.partitionId(),
          diagnostic.jobKey(),
          diagnostic.processInstanceKey(),
          elapsedMillis(startedAtNanos));

      return ZeebeDispatchResult.skipped("command record skipped");
    }

    boolean alreadyProcessed;

    try {
      alreadyProcessed = dedupPort.alreadyProcessed(record);
    } catch (RuntimeException exception) {
      LOG.error(
          "zeebe_export_dedup_check_failed"
              + " valueType={} intent={} recordKey={}"
              + " position={} partitionId={}"
              + " jobKey={} processInstanceKey={}"
              + " elapsedMs={} errorType={} errorMessage={}",
          diagnostic.valueType(),
          diagnostic.intent(),
          diagnostic.recordKey(),
          diagnostic.position(),
          diagnostic.partitionId(),
          diagnostic.jobKey(),
          diagnostic.processInstanceKey(),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);

      throw exception;
    }

    if (alreadyProcessed) {
      LOG.debug(
          "zeebe_export_record_skipped"
              + " reason=already_processed"
              + " valueType={} intent={} recordKey={}"
              + " position={} partitionId={}"
              + " jobKey={} processInstanceKey={}"
              + " elapsedMs={}",
          diagnostic.valueType(),
          diagnostic.intent(),
          diagnostic.recordKey(),
          diagnostic.position(),
          diagnostic.partitionId(),
          diagnostic.jobKey(),
          diagnostic.processInstanceKey(),
          elapsedMillis(startedAtNanos));

      return ZeebeDispatchResult.skipped("record already processed");
    }

    try {
      ZeebeDispatchResult result = dispatcher.dispatch(record);

      LOG.debug(
          "zeebe_export_record_dispatched"
              + " valueType={} intent={} recordKey={}"
              + " position={} jobKey={} processInstanceKey={}"
              + " handled={} handlerName={} message={}",
          diagnostic.valueType(),
          diagnostic.intent(),
          diagnostic.recordKey(),
          diagnostic.position(),
          diagnostic.jobKey(),
          diagnostic.processInstanceKey(),
          result.handled(),
          result.handlerName(),
          result.message());

      dedupPort.markProcessed(record);

      LOG.debug(
          "zeebe_export_record_processing_finished"
              + " valueType={} intent={} recordKey={}"
              + " position={} partitionId={}"
              + " jobKey={} processInstanceKey={}"
              + " handled={} handlerName={}"
              + " dedupMarked=true elapsedMs={}",
          diagnostic.valueType(),
          diagnostic.intent(),
          diagnostic.recordKey(),
          diagnostic.position(),
          diagnostic.partitionId(),
          diagnostic.jobKey(),
          diagnostic.processInstanceKey(),
          result.handled(),
          result.handlerName(),
          elapsedMillis(startedAtNanos));

      return result;
    } catch (RuntimeException exception) {
      LOG.error(
          "zeebe_export_record_processing_failed"
              + " valueType={} intent={} recordType={}"
              + " recordKey={} position={} partitionId={}"
              + " jobKey={} processInstanceKey={}"
              + " elementInstanceKey={} variableName={}"
              + " elapsedMs={} errorType={} errorMessage={}",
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
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);

      deadLetter.record(record, exception.getMessage(), exception);

      LOG.warn(
          "zeebe_export_record_dead_lettered"
              + " valueType={} intent={} recordKey={}"
              + " position={} jobKey={} processInstanceKey={}"
              + " reason={}",
          diagnostic.valueType(),
          diagnostic.intent(),
          diagnostic.recordKey(),
          diagnostic.position(),
          diagnostic.jobKey(),
          diagnostic.processInstanceKey(),
          exception.getMessage());

      throw exception;
    }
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

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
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
      String variableName) {}
}
