package com.workflowplatform.core.usertask.dto.request;

import java.util.Map;

public record CompleteUserTaskRequest(Map<String, Object> variables, String action, String reason) {

  public CompleteUserTaskRequest {
    variables = variables == null ? Map.of() : Map.copyOf(variables);
  }
}
