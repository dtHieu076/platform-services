package com.workflowplatform.core.processinstance.integration.zeebeexport;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.ZeebeExportRecordHandler;
import com.workflowplatform.core.processinstance.dto.request.AppendTimelineEventRequest;
import com.workflowplatform.core.processinstance.dto.request.SyncProcessInstanceElementRecordRequest;
import com.workflowplatform.core.processinstance.dto.request.SyncProcessInstanceRecordRequest;
import com.workflowplatform.core.processinstance.dto.request.SyncProcessInstanceVariableRecordRequest;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.entity.enums.TimelineEventSource;
import com.workflowplatform.core.processinstance.entity.enums.TimelineEventType;
import com.workflowplatform.core.processinstance.integration.port.ProcessDefinitionLookupPort;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.processinstance.service.ProcessInstanceSyncService;
import com.workflowplatform.core.processinstance.service.ProcessInstanceTimelineService;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
import com.workflowplatform.core.shared.port.CachePort;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessInstanceZeebeExportAdapter implements ZeebeExportRecordHandler {

  private static final Logger LOG =
      LoggerFactory.getLogger(ProcessInstanceZeebeExportAdapter.class);

  private static final String ENV_CACHE_PREFIX = "zeebe:env:";

  private final ProcessInstanceRepository instances;
  private final ProcessInstanceSyncService sync;
  private final ProcessInstanceTimelineService timeline;
  private final UiRealtimePublisher realtime;
  private final ObjectMapper objectMapper;
  private final CachePort cache;
  private final ProcessDefinitionLookupPort definitions;

  @Override
  public String valueType() {
    return "PROCESS_INSTANCE";
  }

  @Override
  public boolean supports(ZeebeExportedRecord record) {
    if (record == null || record.valueType() == null) {
      return false;
    }
    String valueType = record.valueType();
    return "PROCESS_INSTANCE".equals(valueType) || "VARIABLE".equals(valueType);
  }

  @Override
  public void handle(ZeebeExportedRecord record) {
    Objects.requireNonNull(record, "record");

    String valueType = record.valueType();

    if ("VARIABLE".equals(valueType)) {
      handleVariable(record);
    } else {
      handleProcessInstance(record);
    }
  }

  @Override
  public void handleBatch(java.util.List<ZeebeExportedRecord> records) {
    if (records == null || records.isEmpty()) return;

    // Group theo intent để giảm số transaction
    java.util.Map<String, java.util.List<ZeebeExportedRecord>> byIntent =
        new java.util.LinkedHashMap<>();
    for (ZeebeExportedRecord r : records) {
      String intent = r.intent() == null ? "UNKNOWN" : r.intent();
      byIntent.computeIfAbsent(intent, k -> new java.util.ArrayList<>()).add(r);
    }

    // Xử lý tuần tự trong batch, mỗi record đã có walSequence đảm bảo ordering
    for (ZeebeExportedRecord r : records) {
      try {
        handle(r);
      } catch (RuntimeException e) {
        LOG.error("batch_handle_record_failed recordKey={} error={}", r.key(), e.getMessage());
        throw e;
      }
    }
  }

  // ============================================================
  // PROCESS INSTANCE / ELEMENT
  // ============================================================

  private void handleProcessInstance(ZeebeExportedRecord record) {
    JsonNode value = record.value();
    if (value == null || value.isMissingNode()) {
      LOG.warn("process_instance_record_skipped reason=missing_value intent={}", intent(record));
      return;
    }

    long processInstanceKey = value.path("processInstanceKey").asLong();
    if (processInstanceKey <= 0L) {
      LOG.warn(
          "process_instance_record_skipped reason=invalid_process_instance_key "
              + "processInstanceKey={} intent={}",
          processInstanceKey,
          intent(record));
      return;
    }

    String bpmnElementType = value.path("bpmnElementType").asText("");
    String intent = intent(record);
    Instant occurredAt = record.timestamp() == null ? Instant.now() : record.timestamp();
    long position = extractPosition(record);

    if ("PROCESS".equals(bpmnElementType)) {
      syncInstanceLifecycle(
          processInstanceKey,
          value.path("bpmnProcessId").asText(null),
          intent,
          occurredAt,
          position);
      return;
    }

    syncElement(record, processInstanceKey, intent, occurredAt, position);
  }

  private void syncInstanceLifecycle(
      long processInstanceKey,
      String processKey,
      String intent,
      Instant occurredAt,
      long position) {

    // ── 1. Sync vào DB: Update DB row — status = completed hoặc terminated.  ──
    sync.syncInstance(
        new SyncProcessInstanceRecordRequest(processInstanceKey, intent, occurredAt, position));

    TimelineEventType event =
        switch (intent) {
          case "ELEMENT_COMPLETED" -> TimelineEventType.INSTANCE_COMPLETED;
          case "ELEMENT_TERMINATED" -> TimelineEventType.INSTANCE_TERMINATED;
          default -> null;
        };
    if (event == null) {
      return;
    }

    ProcessInstanceEntity instance =
        resolveOrCreatePlaceholder(processInstanceKey, processKey, occurredAt);
    if (instance == null) {
      LOG.debug(
          "process_instance_event_deferred reason=no_placeholder_context "
              + "processInstanceKey={} intent={} position={}",
          processInstanceKey,
          intent,
          position);
      return;
    }

    // Publish WS để FE cập nhật status = completed/terminated
    realtime.publishInstanceStatus(
        instance.getEnvironmentId(),
        instance.getId(),
        instance.getStatus(),
        null,
        instance.getEndTime());

    timeline.append(
        AppendTimelineEventRequest.builder()
            .processInstanceId(instance.getId())
            .environmentId(instance.getEnvironmentId())
            .occurredAt(occurredAt)
            .zeebePosition(position)
            .eventType(event)
            .source(TimelineEventSource.ZEEBE_EXPORT)
            .metadata(Map.of("intent", intent))
            .build());
  }

  private void syncElement(
      ZeebeExportedRecord record,
      long processInstanceKey,
      String intent,
      Instant occurredAt,
      long position) {

    JsonNode value = record.value();
    // SEQUENCE_FLOW là connector, không phải step người dùng cần thấy trong Story/Progress.
    // Zeebe không emit ELEMENT_COMPLETED cho nó → nếu persist sẽ kẹt state=active mãi.
    if ("SEQUENCE_FLOW".equals(value.path("bpmnElementType").asText(""))) {
      return;
    }

    String processKey = value.path("bpmnProcessId").asText(null);
    ProcessInstanceEntity instance =
        resolveOrCreatePlaceholder(processInstanceKey, processKey, occurredAt);

    if (instance == null) {
      LOG.debug(
          "process_element_record_deferred reason=no_placeholder_context "
              + "processInstanceKey={} elementId={} intent={}",
          processInstanceKey,
          value.path("elementId").asText(null),
          intent);
      return;
    }

    long elementInstanceKey = record.key() != null ? record.key() : 0L;
    if (elementInstanceKey <= 0L) {
      elementInstanceKey = value.path("elementInstanceKey").asLong();
    }
    if (elementInstanceKey <= 0L) {
      LOG.warn(
          "process_element_record_skipped reason=invalid_element_instance_key "
              + "processInstanceKey={} intent={}",
          processInstanceKey,
          intent);
      return;
    }

    sync.syncElement(
        new SyncProcessInstanceElementRecordRequest(
            instance.getId(),
            elementInstanceKey,
            value.path("elementId").asText(""),
            value.path("bpmnElementName").asText(null),
            value.path("bpmnElementType").asText("UNKNOWN"),
            intent,
            occurredAt,
            position));

    TimelineEventType event =
        switch (intent) {
          case "ELEMENT_ACTIVATING", "ELEMENT_ACTIVATED" -> TimelineEventType.ELEMENT_ACTIVATED;
          case "ELEMENT_COMPLETING", "ELEMENT_COMPLETED" -> TimelineEventType.ELEMENT_COMPLETED;
          case "ELEMENT_TERMINATING", "ELEMENT_TERMINATED" -> TimelineEventType.ELEMENT_TERMINATED;
          default -> null;
        };
    if (event == null) {
      return;
    }

    timeline.append(
        AppendTimelineEventRequest.builder()
            .processInstanceId(instance.getId())
            .environmentId(instance.getEnvironmentId())
            .occurredAt(occurredAt)
            .zeebePosition(position)
            .eventType(event)
            .source(TimelineEventSource.ZEEBE_EXPORT)
            .elementId(value.path("elementId").asText(null))
            .elementName(value.path("bpmnElementName").asText(null))
            .elementInstanceKey(elementInstanceKey)
            .metadata(
                Map.of("elementType", value.path("bpmnElementType").asText(""), "intent", intent))
            .build());

    String elementId = value.path("elementId").asText(null);
    String elementName = value.path("bpmnElementName").asText(null);
    String elementType = value.path("bpmnElementType").asText("");

    switch (event) {
      case ELEMENT_ACTIVATED ->
          realtime.publishElementActivated(
              instance.getEnvironmentId(),
              instance.getId(),
              elementId,
              elementName,
              elementType,
              elementInstanceKey,
              occurredAt);

      case ELEMENT_COMPLETED ->
          realtime.publishElementCompleted(
              instance.getEnvironmentId(),
              instance.getId(),
              elementId,
              elementName,
              elementType,
              elementInstanceKey,
              "completed",
              occurredAt);

      case ELEMENT_TERMINATED ->
          realtime.publishElementCompleted(
              instance.getEnvironmentId(),
              instance.getId(),
              elementId,
              elementName,
              elementType,
              elementInstanceKey,
              "terminated",
              occurredAt);

      default -> {
        // no-op cho các event khác
      }
    }
  }

  // ============================================================
  // VARIABLE
  // ============================================================

  private void handleVariable(ZeebeExportedRecord record) {
    JsonNode value = record.value();
    if (value == null || value.isMissingNode()) {
      LOG.warn("variable_record_skipped reason=missing_value intent={}", intent(record));
      return;
    }

    long processInstanceKey = value.path("processInstanceKey").asLong();
    String variableName = value.path("name").asText(null);
    long scopeKey = value.path("scopeKey").asLong();
    long position = extractPosition(record);
    String intent = intent(record);

    if (processInstanceKey <= 0L) {
      LOG.warn(
          "variable_record_skipped reason=invalid_process_instance_key "
              + "processInstanceKey={} variableName={}",
          processInstanceKey,
          variableName);
      return;
    }

    String processKey = value.path("bpmnProcessId").asText(null);
    ProcessInstanceEntity instance =
        resolveOrCreatePlaceholder(
            processInstanceKey,
            processKey,
            record.timestamp() == null ? Instant.now() : record.timestamp());
    if (instance == null) {
      LOG.debug(
          "variable_record_deferred reason=no_placeholder_context "
              + "processInstanceKey={} variableName={}",
          processInstanceKey,
          variableName);
      return;
    }
    if (variableName == null || variableName.isBlank()) {
      LOG.warn(
          "variable_record_skipped reason=blank_variable_name " + "processInstanceId={}",
          instance.getId());
      return;
    }

    ParsedVariable parsed = parseVariableValue(value.path("value"));
    Instant occurredAt = record.timestamp() == null ? Instant.now() : record.timestamp();

    sync.syncVariable(
        new SyncProcessInstanceVariableRecordRequest(
            instance.getId(),
            variableName,
            scopeKey <= 0L ? null : scopeKey,
            parsed.value(),
            occurredAt,
            position));

    timeline.append(
        AppendTimelineEventRequest.builder()
            .processInstanceId(instance.getId())
            .environmentId(instance.getEnvironmentId())
            .occurredAt(occurredAt)
            .zeebePosition(position)
            .eventType(TimelineEventType.VARIABLE_UPDATED)
            .source(TimelineEventSource.ZEEBE_EXPORT)
            .elementInstanceKey(scopeKey <= 0L ? null : scopeKey)
            .variablesEmitted(parsed.value())
            .metadata(Map.of("variableName", variableName))
            .build());

    realtime.publishVariableUpdated(
        instance.getEnvironmentId(),
        instance.getId(),
        variableName,
        parsed.value(),
        scopeKey <= 0L ? null : scopeKey,
        occurredAt);
  }

  /**
   * Tìm instance theo zeebeKey. Nếu chưa có: - Đọc environmentId từ cache (do REST start() put vào)
   * - Nếu cache hit → tạo placeholder - Nếu cache miss → trả null (record sẽ được REST enrich sau)
   */
  private ProcessInstanceEntity resolveOrCreatePlaceholder(
      long zeebeProcessInstanceKey, String processKey, Instant occurredAt) {

    // 1. Fast path
    ProcessInstanceEntity existing =
        instances.findByZeebeProcessInstanceKey(zeebeProcessInstanceKey).orElse(null);
    if (existing != null) return existing;

    // 2. Cache env
    String cachedEnvId =
        cache.get(ENV_CACHE_PREFIX + zeebeProcessInstanceKey, String.class).orElse(null);
    if (cachedEnvId == null) {
      LOG.debug(
          "placeholder_creation_skipped reason=env_cache_miss zeebeKey={} processKey={}",
          zeebeProcessInstanceKey,
          processKey);
      return null;
    }

    UUID environmentId;
    try {
      environmentId = UUID.fromString(cachedEnvId);
    } catch (IllegalArgumentException ex) {
      LOG.error(
          "placeholder_creation_failed reason=invalid_env_id zeebeKey={} cachedEnvId={}",
          zeebeProcessInstanceKey,
          cachedEnvId);
      return null;
    }

    // 3. bắt buộc phải có processKey để lookup definition (schema NOT NULL)
    if (processKey == null || processKey.isBlank()) {
      LOG.debug(
          "placeholder_creation_skipped reason=missing_process_key zeebeKey={}",
          zeebeProcessInstanceKey);
      return null;
    }

    // 4. lookup process_definition_id
    var definitionOpt = definitions.findByProcessKey(environmentId, processKey);
    if (definitionOpt.isEmpty()) {
      LOG.debug(
          "placeholder_creation_skipped reason=definition_not_found zeebeKey={} envId={}"
              + " processKey={}",
          zeebeProcessInstanceKey,
          environmentId,
          processKey);
      return null;
    }
    var definition = definitionOpt.get();

    // 5. Tạo placeholder với đầy đủ FK
    try {
      ProcessInstanceEntity placeholder =
          ProcessInstanceEntity.createPlaceholder(
              zeebeProcessInstanceKey,
              environmentId,
              processKey,
              definition.processDefinitionId(),
              definition.latestVersion(),
              occurredAt);

      ProcessInstanceEntity saved = instances.save(placeholder);
      LOG.info(
          "process_instance_placeholder_created zeebeKey={} envId={} processKey={} defId={}",
          zeebeProcessInstanceKey,
          environmentId,
          processKey,
          definition.processDefinitionId());
      return saved;

    } catch (RuntimeException ex) {
      LOG.error(
          "placeholder_creation_failed zeebeKey={} cachedEnvId={} error={}",
          zeebeProcessInstanceKey,
          cachedEnvId,
          ex.getMessage(),
          ex);
      return null;
    }
  }

  // ============================================================
  // VARIABLE PARSING
  // ============================================================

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
          "variable_value_parse_fallback rawNodeType={} textLength={} error={}",
          rawValue.getNodeType(),
          text.length(),
          exception.getMessage());
      return new ParsedVariable(Map.of("raw", text), "raw", true);
    }
  }

  private record ParsedVariable(
      Map<String, Object> value, String representation, boolean fallbackUsed) {}

  // ============================================================
  // HELPERS
  // ============================================================

  private static String intent(ZeebeExportedRecord record) {
    return record.intent() == null ? "" : record.intent();
  }

  private static long extractPosition(ZeebeExportedRecord record) {
    if (record == null || record.position() == null) {
      return 0L;
    }
    return record.position();
  }
}
