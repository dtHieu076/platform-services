package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Chuyển 1 {@link ZeebeExportedRecord} thành payload JSON cho timeline event. Trả null nếu record
 * không sinh ra timeline event (ví dụ COMMAND, SEQUENCE_FLOW).
 */
@Component
@RequiredArgsConstructor
public class TimelineOutboxBuilder {

  private final ObjectMapper objectMapper;

  public String buildFromRecord(ZeebeExportedRecord record, UUID environmentId) {
    if (record == null || environmentId == null) return null;
    if (record.value() == null || record.value().isMissingNode()) return null;

    String valueType = record.valueType() == null ? "" : record.valueType().trim().toUpperCase();
    String intent = record.intent() == null ? "" : record.intent();

    String eventType = mapToTimelineEventType(valueType, intent);
    if (eventType == null) return null;

    long piKey = record.processInstanceKey() == null ? 0L : record.processInstanceKey();
    if (piKey <= 0L) return null;
    UUID piId = ProcessInstanceEntity.deterministicId(piKey);

    try {
      ObjectNode node = objectMapper.createObjectNode();
      node.put("processInstanceId", piId.toString());
      node.put("environmentId", environmentId.toString());
      node.put("zeebePosition", record.position());
      node.put("eventType", eventType);
      node.put("source", "ZEEBE_EXPORT");
      node.put(
          "occurredAt",
          record.timestamp() == null ? Instant.now().toString() : record.timestamp().toString());

      if (record.value().hasNonNull("elementId")) {
        node.put("elementId", record.value().path("elementId").asText());
      }
      if (record.value().hasNonNull("elementInstanceKey")) {
        node.put("elementInstanceKey", record.value().path("elementInstanceKey").asLong());
      }
      if (record.value().hasNonNull("jobKey")) {
        node.put("jobKey", record.value().path("jobKey").asLong());
      }
      if (record.value().hasNonNull("type")) {
        node.put("topicName", record.value().path("type").asText());
      }
      if (record.value().hasNonNull("errorCode")) {
        node.put("errorCode", record.value().path("errorCode").asText());
      }
      if (record.value().hasNonNull("errorMessage")) {
        node.put("errorMessage", record.value().path("errorMessage").asText());
      }
      if (record.value().hasNonNull("name")) {
        node.put("variableName", record.value().path("name").asText());
      }

      ObjectNode metadata = node.putObject("metadata");
      metadata.put("intent", intent);
      metadata.put("valueType", valueType);
      if (record.key() != null) metadata.put("recordKey", record.key());

      return objectMapper.writeValueAsString(node);
    } catch (JsonProcessingException e) {
      return null;
    }
  }

  private String mapToTimelineEventType(String valueType, String intent) {
    return switch (valueType) {
      case "PROCESS_INSTANCE" ->
          switch (intent) {
            case "ELEMENT_COMPLETED" -> "INSTANCE_COMPLETED";
            case "ELEMENT_TERMINATED" -> "INSTANCE_TERMINATED";
            case "ELEMENT_ACTIVATING", "ELEMENT_ACTIVATED" -> "ELEMENT_ACTIVATED";
            case "ELEMENT_COMPLETING" -> "ELEMENT_COMPLETED";
            case "ELEMENT_TERMINATING" -> "ELEMENT_TERMINATED";
            default -> null;
          };
      case "JOB" ->
          switch (intent) {
            case "CREATED", "ACTIVATED" -> "JOB_ACTIVATED";
            case "COMPLETED" -> "JOB_COMPLETED";
            case "FAILED" -> "JOB_FAILED";
            case "CANCELED" -> "JOB_CANCELED";
            default -> null;
          };
      case "INCIDENT" ->
          switch (intent) {
            case "CREATED" -> "INCIDENT_OPENED";
            case "RESOLVED" -> "INCIDENT_RESOLVED";
            default -> null;
          };
      case "USER_TASK" ->
          switch (intent) {
            case "CREATED" -> "USER_TASK_CREATED";
            case "ASSIGNED", "CLAIMED" -> "USER_TASK_CLAIMED";
            case "COMPLETED" -> "USER_TASK_COMPLETED";
            case "CANCELED" -> "USER_TASK_CANCELED";
            default -> null;
          };
      case "VARIABLE" -> "VARIABLE_UPDATED";
      default -> null;
    };
  }
}
