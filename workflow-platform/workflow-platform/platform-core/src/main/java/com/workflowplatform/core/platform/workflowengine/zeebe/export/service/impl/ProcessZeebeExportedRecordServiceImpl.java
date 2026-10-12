package com.workflowplatform.core.platform.workflowengine.zeebe.export.service.impl;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.ProcessZeebeExportedRecordRequest;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeDispatchResultResponse;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DeadLetterPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DispatcherPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.service.ProcessZeebeExportedRecordService;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProcessZeebeExportedRecordServiceImpl implements ProcessZeebeExportedRecordService {

  private static final Logger log =
      LoggerFactory.getLogger(ProcessZeebeExportedRecordServiceImpl.class);

  private final DedupPort dedupPort;
  private final DispatcherPort dispatcher;
  private final DeadLetterPort deadLetter;

  @Override
  public ZeebeDispatchResultResponse process(ProcessZeebeExportedRecordRequest request) {
    Objects.requireNonNull(request, "request");

    ZeebeExportedRecord record = Objects.requireNonNull(request.record(), "record");

    long startedAtNanos = System.nanoTime();

    // 1. Skip command-like records
    if (record.commandLike()) {
      log.debug(
          "zeebe_export_record_skipped reason=record_type_not_processable"
              + " valueType={} intent={} recordType={}"
              + " recordKey={} position={} partitionId={}"
              + " jobKey={} processInstanceKey={}"
              + " elapsedMs={}",
          record.valueType(),
          record.intent(),
          record.recordType(),
          record.key(),
          record.position(),
          record.partitionId(),
          record.jobKey(),
          record.processInstanceKey(),
          elapsedMillis(startedAtNanos));
      return ZeebeDispatchResultResponse.skipped("command record skipped");
    }

    // 2. Dedup check
    if (dedupPort.alreadyProcessed(record)) {
      log.debug(
          "zeebe_export_record_skipped reason=already_processed"
              + " valueType={} intent={} recordKey={}"
              + " position={} partitionId={}"
              + " jobKey={} processInstanceKey={}"
              + " elapsedMs={}",
          record.valueType(),
          record.intent(),
          record.key(),
          record.position(),
          record.partitionId(),
          record.jobKey(),
          record.processInstanceKey(),
          elapsedMillis(startedAtNanos));
      return ZeebeDispatchResultResponse.skipped("record already processed");
    }

    // 3. Dispatch
    try {
      ZeebeDispatchResultResponse result = dispatcher.dispatch(record);
      dedupPort.markProcessed(record);

      log.debug(
          "zeebe_export_record_processing_finished"
              + " valueType={} intent={} recordKey={}"
              + " position={} partitionId={}"
              + " jobKey={} processInstanceKey={}"
              + " handled={} handlerName={}"
              + " dedupMarked=true elapsedMs={}",
          record.valueType(),
          record.intent(),
          record.key(),
          record.position(),
          record.partitionId(),
          record.jobKey(),
          record.processInstanceKey(),
          result.handled(),
          result.handlerName(),
          elapsedMillis(startedAtNanos));

      return result;
    } catch (RuntimeException exception) {
      log.error(
          "zeebe_export_record_processing_failed"
              + " valueType={} intent={} recordType={}"
              + " recordKey={} position={} partitionId={}"
              + " jobKey={} processInstanceKey={}"
              + " elementInstanceKey={} variableName={}"
              + " elapsedMs={} errorType={} errorMessage={}",
          record.valueType(),
          record.intent(),
          record.recordType(),
          record.key(),
          record.position(),
          record.partitionId(),
          record.jobKey(),
          record.processInstanceKey(),
          record.elementInstanceKey(),
          record.variableName(),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);

      deadLetter.record(record, exception.getMessage(), exception);
      throw exception;
    }
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
  }
}
