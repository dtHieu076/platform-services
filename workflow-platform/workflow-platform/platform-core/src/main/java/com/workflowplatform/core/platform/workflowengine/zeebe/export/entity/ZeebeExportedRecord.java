package com.workflowplatform.core.platform.workflowengine.zeebe.export.entity;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;

/** Domain model đại diện cho 1 record từ Zeebe Exporter. */
public record ZeebeExportedRecord(
    long walSequence,
    Long key,
    Long position,
    Integer partitionId,
    String recordType,
    String valueType,
    String intent,
    Instant timestamp,
    JsonNode rawRecord,
    JsonNode value,
    String clusterId) {

  /** Danh sách 5 valueType mà Core muốn đồng bộ */
  private static final Set<String> HANDLED_VALUE_TYPES =
      Set.of("PROCESS_INSTANCE", "VARIABLE", "JOB", "INCIDENT", "USER_TASK");

  public boolean commandLike() {
    return "COMMAND".equalsIgnoreCase(recordType)
        || "COMMAND_REJECTION".equalsIgnoreCase(recordType);
  }

  public boolean handled() {
    if (valueType == null || valueType.isBlank()) {
      return false;
    }
    return HANDLED_VALUE_TYPES.contains(valueType.trim().toUpperCase(Locale.ROOT));
  }

  public String dedupKey() {
    return (clusterId == null ? "" : clusterId)
        + ":"
        + (partitionId == null ? "unknown" : partitionId)
        + ":"
        + (position == null ? "unknown" : position)
        + ":"
        + (key == null ? "unknown" : key);
  }

  public ZeebeExportedRecord withWalSequence(long newSequence) {
    return new ZeebeExportedRecord(
        newSequence,
        key,
        position,
        partitionId,
        recordType,
        valueType,
        intent,
        timestamp,
        rawRecord,
        value,
        clusterId);
  }

  public Long jobKey() {
    if ("JOB".equalsIgnoreCase(valueType)) return key;
    return longField("jobKey");
  }

  public Long processInstanceKey() {
    return longField("processInstanceKey");
  }

  public Long elementInstanceKey() {
    return longField("elementInstanceKey");
  }

  public String elementId() {
    return textField("elementId");
  }

  public String variableName() {
    return textField("name");
  }

  private Long longField(String field) {
    if (value == null) {
      return null;
    }
    JsonNode node = value.path(field);
    return (node.isMissingNode() || node.isNull()) ? null : node.asLong();
  }

  private String textField(String field) {
    if (value == null) {
      return null;
    }
    JsonNode node = value.path(field);
    return (node.isMissingNode() || node.isNull()) ? null : node.asText(null);
  }
}
