package com.workflowplatform.core.processinstance.application.command;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record SyncProcessInstanceVariableRecordCommand(
    UUID processInstanceId,
    String variableName,
    Long scopeElementInstanceKey,
    Map<String, Object> value,
    Instant occurredAt,
    long position) {

  public SyncProcessInstanceVariableRecordCommand {
    value = value == null ? Map.of() : Map.copyOf(value);
  }
}
