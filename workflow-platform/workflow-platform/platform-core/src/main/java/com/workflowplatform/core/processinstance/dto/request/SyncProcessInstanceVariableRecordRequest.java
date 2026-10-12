package com.workflowplatform.core.processinstance.dto.request;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record SyncProcessInstanceVariableRecordRequest(
    UUID processInstanceId,
    String variableName,
    Long scopeElementInstanceKey,
    Map<String, Object> value,
    Instant occurredAt,
    long position) {

  public SyncProcessInstanceVariableRecordRequest {
    value = value == null ? Map.of() : Map.copyOf(value);
  }
}
