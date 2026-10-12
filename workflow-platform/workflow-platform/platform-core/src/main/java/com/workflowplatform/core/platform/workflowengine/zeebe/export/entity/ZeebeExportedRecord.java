package com.workflowplatform.core.platform.workflowengine.zeebe.export.entity;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;

/**
 * Domain model đại diện cho 1 record từ Zeebe Exporter.
 *
 * <p>Gộp các value object cũ (ZeebeRecordKey, ZeebeRecordPosition, ZeebeIntent,
 * ZeebePartitionId, ZeebeRecordType, ZeebeValueType) thành field primitive
 * để giảm boilerplate. Business method inline policy cũ
 * (ZeebeExportDedupPolicy, ZeebeExportRecordTypePolicy).
 */
public record ZeebeExportedRecord(
    Long key,
    Long position,
    Integer partitionId,
    String recordType,
    String valueType,
    String intent,
    Instant timestamp,
    JsonNode rawRecord,
    JsonNode value) {

  /** Whitelist valueType cần persist vào shadow DB — gộp từ ZeebeValueTypeFilter. */
  private static final Set<String> HANDLED_VALUE_TYPES =
      Set.of("PROCESS_INSTANCE", "VARIABLE", "JOB", "INCIDENT", "USER_TASK");

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  /** Record dạng COMMAND/COMMAND_REJECTION — không cần persist. */
  public boolean commandLike() {
    return "COMMAND".equalsIgnoreCase(recordType)
        || "COMMAND_REJECTION".equalsIgnoreCase(recordType);
  }

  /** Record có valueType nằm trong whitelist xử lý. */
  public boolean handled() {
    if (valueType == null || valueType.isBlank()) {
      return false;
    }
    return HANDLED_VALUE_TYPES.contains(valueType.trim().toUpperCase(Locale.ROOT));
  }

  /** Dedup key: partition:position:key. */
  public String dedupKey() {
    return (partitionId == null ? "unknown" : partitionId)
        + ":"
        + (position == null ? "unknown" : position)
        + ":"
        + (key == null ? "unknown" : key);
  }

  // ============================================================
  // QUERY HELPERS (giữ nguyên semantics so với code cũ)
  // ============================================================

  public Long jobKey() {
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
