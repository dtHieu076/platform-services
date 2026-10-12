package com.workflowplatform.core.processinstance.dto.request;

import java.util.Map;

public record StartProcessInstanceRequest(
    String processKey, Map<String, Object> variables, String businessKey, String callerReference) {

  public StartProcessInstanceRequest {
    variables = variables == null ? Map.of() : Map.copyOf(variables);
  }
}
