package com.workflowplatform.core.processinstance.pipeline;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record VariableState(
    String name,
    long scopeKey,
    long zeebeProcessInstanceKey,
    UUID processInstanceId,
    Map<String, Object> value,
    Instant updatedAt,
    long lastPosition) {

  public static VariableState initial(
      String name,
      long scopeKey,
      long piKey,
      UUID piId,
      Map<String, Object> value,
      Instant at,
      long pos) {
    return new VariableState(name, scopeKey, piKey, piId, value, at, pos);
  }
}
