package com.workflowplatform.core.processinstance.infrastructure.zeebeexport;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import com.workflowplatform.core.processinstance.application.command.SyncProcessInstanceElementRecordCommand;
import com.workflowplatform.core.processinstance.application.command.SyncProcessInstanceRecordCommand;
import com.workflowplatform.core.processinstance.application.command.SyncProcessInstanceVariableRecordCommand;
import com.workflowplatform.core.processinstance.application.port.in.SyncProcessInstanceElementRecordUseCase;
import com.workflowplatform.core.processinstance.application.port.in.SyncProcessInstanceRecordUseCase;
import com.workflowplatform.core.processinstance.application.port.in.SyncProcessInstanceVariableRecordUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceRepositoryPort;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineAppendPort;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstance;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventSource;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventType;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ProcessInstanceZeebeExportAdapter implements ZeebeExportRecordHandler {

  private static final Logger LOG =
      LoggerFactory.getLogger(ProcessInstanceZeebeExportAdapter.class);

  /**
   * Số lần retry khi tra instance theo zeebeProcessInstanceKey.
   *
   * <p>Race condition: SDK gọi {@code POST /process-instances} → Core gọi Zeebe {@code start()} →
   * Zeebe sinh record → Exporter gửi record về Core. Exporter có thể tới sớm hơn transaction INSERT
   * instance vài trăm ms. Retry ngắn (500ms × 6 ≈ 3s) đủ để hấp thụ độ trễ này mà không block
   * exporter worker quá lâu.
   */
  private static final int INSTANCE_LOOKUP_MAX_RETRIES = 6;

  private static final long INSTANCE_LOOKUP_RETRY_DELAY_MS = 500L;

  private final ProcessInstanceRepositoryPort instances;
  private final SyncProcessInstanceRecordUseCase instanceSync;
  private final SyncProcessInstanceElementRecordUseCase elementSync;
  private final SyncProcessInstanceVariableRecordUseCase variableSync;
  private final ObjectMapper objectMapper;
  private final ProcessInstanceTimelineAppendPort timeline;

  public ProcessInstanceZeebeExportAdapter(
      ProcessInstanceRepositoryPort instances,
      SyncProcessInstanceRecordUseCase instanceSync,
      SyncProcessInstanceElementRecordUseCase elementSync,
      SyncProcessInstanceVariableRecordUseCase variableSync,
      ObjectMapper objectMapper,
      ProcessInstanceTimelineAppendPort timeline) {

    this.instances = Objects.requireNonNull(instances, "instances");
    this.instanceSync = Objects.requireNonNull(instanceSync, "instanceSync");
    this.elementSync = Objects.requireNonNull(elementSync, "elementSync");
    this.variableSync = Objects.requireNonNull(variableSync, "variableSync");
    this.timeline = Objects.requireNonNull(timeline, "timeline");
    this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
  }

  @Override
  public String valueType() {
    return "PROCESS_INSTANCE";
  }

  @Override
  public boolean supports(ZeebeExportedRecord record) {
    if (record == null || record.valueType() == null) {
      return false;
    }

    String valueType = record.valueType().value();

    return "PROCESS_INSTANCE".equals(valueType) || "VARIABLE".equals(valueType);
  }

  @Override
  public void handle(ZeebeExportedRecord record) {
    Objects.requireNonNull(record, "record");

    String valueType = record.valueType() == null ? null : record.valueType().value();

    long startedAtNanos = System.nanoTime();

    LOG.debug(
        "process_instance_projection_started"
            + " valueType={} intent={} recordKey={}"
            + " position={} partitionId={}"
            + " processInstanceKey={}"
            + " elementInstanceKey={}"
            + " variableName={}",
        valueType,
        intent(record),
        recordKey(record),
        extractPosition(record),
        partitionId(record),
        fieldLong(record.value(), "processInstanceKey"),
        fieldLong(record.value(), "elementInstanceKey"),
        fieldText(record.value(), "name"));

    try {
      if ("VARIABLE".equals(valueType)) {
        handleVariable(record);
      } else {
        handleProcessInstance(record);
      }

      LOG.debug(
          "process_instance_projection_finished"
              + " valueType={} intent={} recordKey={}"
              + " position={} processInstanceKey={}"
              + " elapsedMs={}",
          valueType,
          intent(record),
          recordKey(record),
          extractPosition(record),
          fieldLong(record.value(), "processInstanceKey"),
          elapsedMillis(startedAtNanos));
    } catch (RuntimeException exception) {
      LOG.error(
          "process_instance_projection_failed"
              + " valueType={} intent={} recordKey={}"
              + " position={} partitionId={}"
              + " processInstanceKey={}"
              + " elementInstanceKey={}"
              + " variableName={} elapsedMs={}"
              + " errorType={} errorMessage={}",
          valueType,
          intent(record),
          recordKey(record),
          extractPosition(record),
          partitionId(record),
          fieldLong(record.value(), "processInstanceKey"),
          fieldLong(record.value(), "elementInstanceKey"),
          fieldText(record.value(), "name"),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);

      throw exception;
    }
  }

  private void handleProcessInstance(ZeebeExportedRecord record) {

    JsonNode value = record.value();

    if (value == null || value.isMissingNode()) {
      LOG.warn(
          "process_instance_record_skipped reason=missing_value intent={} position={}",
          intent(record),
          extractPosition(record));
      return;
    }

    long processInstanceKey = value.path("processInstanceKey").asLong();

    if (processInstanceKey <= 0L) {
      LOG.warn(
          "process_instance_record_skipped"
              + " reason=invalid_process_instance_key"
              + " processInstanceKey={} intent={} position={}",
          processInstanceKey,
          intent(record),
          extractPosition(record));
      return;
    }

    String bpmnElementType = value.path("bpmnElementType").asText("");

    String intent = intent(record);
    Instant occurredAt = record.timestamp() == null ? Instant.now() : record.timestamp();
    long position = extractPosition(record);

    if ("PROCESS".equals(bpmnElementType)) {
      LOG.info(
          "process_instance_status_sync_started"
              + " processInstanceKey={} intent={} position={} occurredAt={}",
          processInstanceKey,
          intent,
          position,
          occurredAt);

      instanceSync.execute(
          new SyncProcessInstanceRecordCommand(processInstanceKey, intent, occurredAt, position));

      TimelineEventType instanceEvent =
          switch (intent) {
            case "ELEMENT_COMPLETED" -> TimelineEventType.INSTANCE_COMPLETED;
            case "ELEMENT_TERMINATED" -> TimelineEventType.INSTANCE_TERMINATED;
            default -> null;
          };
      if (instanceEvent != null) {
        ProcessInstance instance = resolveInstanceOrRetry(processInstanceKey);
        if (instance != null) {
          timeline.append(
              AppendTimelineEventCommand.builder()
                  .processInstanceId(instance.id().value())
                  .environmentId(instance.environmentId().value())
                  .occurredAt(occurredAt)
                  .zeebePosition(position)
                  .eventType(instanceEvent)
                  .source(TimelineEventSource.ZEEBE_EXPORT)
                  .metadata(Map.of("intent", intent))
                  .build());
        } else {
          LOG.warn(
              "process_instance_event_skipped"
                  + " reason=instance_unknown_after_retries"
                  + " processInstanceKey={} intent={} position={}",
              processInstanceKey,
              intent,
              position);
        }
      }

      LOG.info(
          "process_instance_status_sync_finished" + " processInstanceKey={} intent={} position={}",
          processInstanceKey,
          intent,
          position);
      return;
    }

    syncElement(record, processInstanceKey, intent, occurredAt, position);
  }

  private void syncElement(
      ZeebeExportedRecord record,
      long processInstanceKey,
      String intent,
      Instant occurredAt,
      long position) {

    JsonNode value = record.value();

    ProcessInstance instance = resolveInstanceOrRetry(processInstanceKey);

    if (instance == null) {
      LOG.warn(
          "process_element_record_skipped"
              + " reason=process_instance_not_found_after_retries"
              + " processInstanceKey={}"
              + " recordKey={} elementId={}"
              + " elementType={} intent={} position={}",
          processInstanceKey,
          recordKey(record),
          value.path("elementId").asText(null),
          value.path("bpmnElementType").asText(null),
          intent,
          position);

      return;
    }

    long elementInstanceKey =
        record.key() != null && record.key().value() != null ? record.key().value() : 0L;

    // Fallback cho một số loại record hiếm khi key không phải element instance key
    if (elementInstanceKey <= 0L) {
      elementInstanceKey = value.path("elementInstanceKey").asLong();
    }

    if (elementInstanceKey <= 0L) {
      LOG.warn(
          "process_element_record_skipped"
              + " reason=invalid_element_instance_key"
              + " processInstanceKey={} recordKey={} elementId={}"
              + " elementType={} intent={} position={}",
          processInstanceKey,
          record.key() == null ? null : record.key().value(),
          value.path("elementId").asText(null),
          value.path("bpmnElementType").asText(null),
          intent,
          position);
      return;
    }

    LOG.debug(
        "process_element_sync_started"
            + " processInstanceId={}"
            + " processInstanceKey={}"
            + " elementInstanceKey={} elementId={}"
            + " elementType={} intent={} position={}",
        instance.id().value(),
        processInstanceKey,
        elementInstanceKey,
        value.path("elementId").asText(null),
        value.path("bpmnElementType").asText(null),
        intent,
        position);

    elementSync.execute(
        new SyncProcessInstanceElementRecordCommand(
            instance.id().value(),
            elementInstanceKey,
            value.path("elementId").asText(""),
            value.path("bpmnElementName").asText(null),
            value.path("bpmnElementType").asText("UNKNOWN"),
            intent,
            occurredAt,
            position));

    TimelineEventType elementEvent =
        switch (intent) {
          case "ELEMENT_ACTIVATING", "ELEMENT_ACTIVATED" -> TimelineEventType.ELEMENT_ACTIVATED;
          case "ELEMENT_COMPLETING", "ELEMENT_COMPLETED" -> TimelineEventType.ELEMENT_COMPLETED;
          case "ELEMENT_TERMINATING", "ELEMENT_TERMINATED" -> TimelineEventType.ELEMENT_TERMINATED;
          default -> null;
        };
    if (elementEvent != null) {
      timeline.append(
          AppendTimelineEventCommand.builder()
              .processInstanceId(instance.id().value())
              .environmentId(instance.environmentId().value())
              .occurredAt(occurredAt)
              .zeebePosition(position)
              .eventType(elementEvent)
              .source(TimelineEventSource.ZEEBE_EXPORT)
              .elementId(value.path("elementId").asText(null))
              .elementName(value.path("bpmnElementName").asText(null))
              .elementInstanceKey(elementInstanceKey)
              .metadata(
                  Map.of("elementType", value.path("bpmnElementType").asText(""), "intent", intent))
              .build());
    }

    LOG.debug(
        "process_element_sync_finished"
            + " processInstanceId={}"
            + " processInstanceKey={}"
            + " elementInstanceKey={} elementId={}"
            + " intent={} position={}",
        instance.id().value(),
        processInstanceKey,
        elementInstanceKey,
        value.path("elementId").asText(null),
        intent,
        position);
  }

  private void handleVariable(ZeebeExportedRecord record) {

    JsonNode value = record.value();

    if (value == null || value.isMissingNode()) {
      LOG.warn(
          "variable_record_skipped" + " reason=missing_value" + " intent={} position={}",
          intent(record),
          extractPosition(record));

      return;
    }

    long processInstanceKey = value.path("processInstanceKey").asLong();

    String variableName = value.path("name").asText(null);

    long scopeKey = value.path("scopeKey").asLong();

    long position = extractPosition(record);
    String intent = intent(record);

    LOG.info(
        "variable_record_received"
            + " processInstanceKey={}"
            + " variableName={} scopeKey={}"
            + " intent={} position={}"
            + " recordKey={} partitionId={}",
        processInstanceKey,
        variableName,
        scopeKey,
        intent,
        position,
        recordKey(record),
        partitionId(record));

    if (processInstanceKey <= 0L) {
      LOG.warn(
          "variable_record_skipped"
              + " reason=invalid_process_instance_key"
              + " processInstanceKey={}"
              + " variableName={} scopeKey={}"
              + " intent={} position={}",
          processInstanceKey,
          variableName,
          scopeKey,
          intent,
          position);

      return;
    }

    ProcessInstance instance = resolveInstanceOrRetry(processInstanceKey);

    if (instance == null) {
      LOG.warn(
          "variable_record_skipped"
              + " reason=process_instance_not_found_after_retries"
              + " processInstanceKey={}"
              + " variableName={} scopeKey={}"
              + " intent={} position={}",
          processInstanceKey,
          variableName,
          scopeKey,
          intent,
          position);

      return;
    }

    if (variableName == null || variableName.isBlank()) {

      LOG.warn(
          "variable_record_skipped"
              + " reason=blank_variable_name"
              + " processInstanceKey={}"
              + " processInstanceId={}"
              + " scopeKey={} intent={} position={}",
          processInstanceKey,
          instance.id().value(),
          scopeKey,
          intent,
          position);

      return;
    }

    ParsedVariable parsed = parseVariableValue(value.path("value"));

    Instant occurredAt = record.timestamp() == null ? Instant.now() : record.timestamp();

    LOG.info(
        "variable_projection_sync_started"
            + " processInstanceId={}"
            + " processInstanceKey={}"
            + " variableName={} scopeKey={}"
            + " intent={} position={}"
            + " parsedRepresentation={}"
            + " parsedEntryCount={}"
            + " fallbackUsed={}",
        instance.id().value(),
        processInstanceKey,
        variableName,
        scopeKey,
        intent,
        position,
        parsed.representation(),
        parsed.value().size(),
        parsed.fallbackUsed());

    variableSync.execute(
        new SyncProcessInstanceVariableRecordCommand(
            instance.id().value(),
            variableName,
            scopeKey <= 0L ? null : scopeKey,
            parsed.value(),
            occurredAt,
            position));

    timeline.append(
        AppendTimelineEventCommand.builder()
            .processInstanceId(instance.id().value())
            .environmentId(instance.environmentId().value())
            .occurredAt(occurredAt)
            .zeebePosition(position)
            .eventType(TimelineEventType.VARIABLE_UPDATED)
            .source(TimelineEventSource.ZEEBE_EXPORT)
            .elementInstanceKey(scopeKey <= 0L ? null : scopeKey)
            .variablesEmitted(parsed.value())
            .metadata(Map.of("variableName", variableName))
            .build());

    LOG.info(
        "variable_projection_sync_finished"
            + " processInstanceId={}"
            + " processInstanceKey={}"
            + " variableName={} scopeKey={}"
            + " intent={} position={}"
            + " parsedRepresentation={}",
        instance.id().value(),
        processInstanceKey,
        variableName,
        scopeKey,
        intent,
        position,
        parsed.representation());
  }

  // -----------------------------------------------------------------
  // Instance lookup with race-condition handling
  // -----------------------------------------------------------------

  /**
   * Tra instance theo {@code zeebeProcessInstanceKey} với retry ngắn.
   *
   * <p>Xử lý race condition khi Exporter gửi record về Core sớm hơn transaction INSERT instance của
   * {@code StartProcessInstanceHandler}. Trường hợp này xảy ra ở mọi instance mới vì Zeebe sinh
   * PROCESS_INSTANCE_CREATION record ngay khi nhận lệnh start, trong khi Core chỉ commit instance
   * sau khi gRPC trả về.
   *
   * <p>Chiến lược: retry tối đa {@link #INSTANCE_LOOKUP_MAX_RETRIES} lần, mỗi lần cách nhau {@link
   * #INSTANCE_LOOKUP_RETRY_DELAY_MS} ms (tổng ~3 giây). Nếu vẫn không thấy thì trả {@code null} để
   * caller skip record — tránh block exporter worker vô hạn trong trường hợp instance thực sự không
   * tồn tại (VD: instance thuộc environment khác, hoặc đã bị xoá).
   *
   * <p>Lưu ý về thread: phương thức này block exporter worker thread. Với 6 retry × 500ms = 3s, cần
   * đảm bảo thread pool của {@code ZeebeExportRecordWorker} đủ lớn khi scale. Hiện tại worker chạy
   * single-thread — nếu thấy nhiều instance bị retry đồng thời, cân nhắc tăng pool size của worker.
   */
  private ProcessInstance resolveInstanceOrRetry(long zeebeProcessInstanceKey) {
    ProcessInstance instance =
        instances.findByZeebeProcessInstanceKey(zeebeProcessInstanceKey).orElse(null);
    if (instance != null) {
      return instance;
    }

    for (int attempt = 1; attempt <= INSTANCE_LOOKUP_MAX_RETRIES; attempt++) {
      try {
        Thread.sleep(INSTANCE_LOOKUP_RETRY_DELAY_MS);
      } catch (InterruptedException ie) {
        Thread.currentThread().interrupt();
        LOG.warn(
            "instance_lookup_retry_interrupted zeebeKey={} attempt={}",
            zeebeProcessInstanceKey,
            attempt);
        return null;
      }
      instance = instances.findByZeebeProcessInstanceKey(zeebeProcessInstanceKey).orElse(null);
      if (instance != null) {
        LOG.info(
            "process_instance_lookup_recovered zeebeKey={} afterAttempts={}",
            zeebeProcessInstanceKey,
            attempt);
        return instance;
      }
    }
    return null;
  }

  private long extractPosition(ZeebeExportedRecord record) {

    if (record == null || record.position() == null || record.position().value() == null) {

      return 0L;
    }

    return record.position().value();
  }

  private ParsedVariable parseVariableValue(JsonNode rawValue) {

    if (rawValue == null || rawValue.isMissingNode() || rawValue.isNull()) {

      return new ParsedVariable(Map.of(), "null", false);
    }

    String text = rawValue.isTextual() ? rawValue.asText() : rawValue.toString();

    try {
      JsonNode parsed = objectMapper.readTree(text);

      if (parsed.isObject()) {
        Map<String, Object> converted = objectMapper.convertValue(parsed, new TypeReference<>() {});

        return new ParsedVariable(converted, "object", false);
      }

      Object converted = objectMapper.convertValue(parsed, Object.class);

      return new ParsedVariable(
          Map.of("value", converted), parsed.getNodeType().name().toLowerCase(), false);
    } catch (Exception exception) {
      LOG.warn(
          "variable_value_parse_fallback"
              + " rawNodeType={} textLength={}"
              + " errorType={} errorMessage={}",
          rawValue.getNodeType(),
          text.length(),
          exception.getClass().getName(),
          exception.getMessage());

      return new ParsedVariable(Map.of("raw", text), "raw", true);
    }
  }

  private static String intent(ZeebeExportedRecord record) {

    return record.intent() == null ? "" : record.intent().value();
  }

  private static Long recordKey(ZeebeExportedRecord record) {

    return record.key() == null ? null : record.key().value();
  }

  private static Integer partitionId(ZeebeExportedRecord record) {

    return record.partitionId() == null ? null : record.partitionId().value();
  }

  private static Long fieldLong(JsonNode value, String field) {

    if (value == null
        || value.isMissingNode()
        || value.path(field).isMissingNode()
        || value.path(field).isNull()) {

      return null;
    }

    return value.path(field).asLong();
  }

  private static String fieldText(JsonNode value, String field) {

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

  private record ParsedVariable(
      Map<String, Object> value, String representation, boolean fallbackUsed) {}
}
