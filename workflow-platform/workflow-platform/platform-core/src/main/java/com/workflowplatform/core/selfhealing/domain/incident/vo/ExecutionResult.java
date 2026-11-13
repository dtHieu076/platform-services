package com.workflowplatform.core.selfhealing.domain.incident.vo;

import java.util.Map;
import java.util.Objects;

public record ExecutionResult(boolean success, String message, Map<String, Object> data) {

  public ExecutionResult {
    data = data == null ? Map.of() : Map.copyOf(data);
  }

  public static ExecutionResult ok(String message, Map<String, Object> data) {
    return new ExecutionResult(true, message, data);
  }

  public static ExecutionResult fail(String message, Map<String, Object> data) {
    Objects.requireNonNull(message, "message");
    return new ExecutionResult(false, message, data);
  }
}
