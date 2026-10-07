package com.workflowplatform.core.processinstance.domain.model;

import com.workflowplatform.core.processinstance.domain.valueobject.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ProcessInstanceVariable(
    UUID id,
    ProcessInstanceId processInstanceId,
    ProcessInstanceVariableName name,
    ElementInstanceKey scopeElementInstanceKey,
    Map<String, Object> value,
    Instant updatedAt,
    long position) {

  public ProcessInstanceVariable {
    value = value == null ? Map.of() : Map.copyOf(value);
  }

  public static ProcessInstanceVariable create(
      UUID processInstanceId,
      String name,
      Long scopeKey,
      Map<String, Object> value,
      Instant updatedAt,
      long position) {
    return new ProcessInstanceVariable(
        UUID.randomUUID(),
        ProcessInstanceId.of(processInstanceId),
        ProcessInstanceVariableName.of(name),
        scopeKey == null ? null : ElementInstanceKey.of(scopeKey),
        value,
        updatedAt,
        position);
  }
}
