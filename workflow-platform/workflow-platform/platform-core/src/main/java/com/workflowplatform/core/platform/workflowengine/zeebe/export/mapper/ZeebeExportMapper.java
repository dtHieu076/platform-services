package com.workflowplatform.core.platform.workflowengine.zeebe.export.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import java.time.Instant;

public final class ZeebeExportMapper {

  private ZeebeExportMapper() {}

  public static ZeebeExportedRecord toDomain(JsonNode record) {
    return toDomain(record, 0L, "");
  }

  public static ZeebeExportedRecord toDomain(JsonNode record, long walSequence) {
    return toDomain(record, walSequence, "");
  }

  public static ZeebeExportedRecord toDomain(JsonNode record, long walSequence, String clusterId) {
    return new ZeebeExportedRecord(
        walSequence,
        nullableLong(record.path("key")),
        nullableLong(record.path("position")),
        nullableInt(record.path("partitionId")),
        text(record.path("recordType")),
        text(record.path("valueType")),
        text(record.path("intent")),
        timestamp(record),
        record,
        record.path("value"),
        clusterId == null ? "" : clusterId);
  }

  private static Long nullableLong(JsonNode node) {
    return node == null || node.isMissingNode() || node.isNull() ? null : node.asLong();
  }

  private static Integer nullableInt(JsonNode node) {
    return node == null || node.isMissingNode() || node.isNull() ? null : node.asInt();
  }

  private static String text(JsonNode node) {
    return node == null || node.isMissingNode() || node.isNull() ? "" : node.asText("");
  }

  private static Instant timestamp(JsonNode record) {
    JsonNode ts = record.path("timestamp");
    if (ts.isMissingNode() || ts.isNull()) return null;
    if (ts.isNumber()) return Instant.ofEpochMilli(ts.asLong());
    try {
      return Instant.parse(ts.asText());
    } catch (RuntimeException ex) {
      return null;
    }
  }
}
