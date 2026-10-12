package com.workflowplatform.core.bpmnevent.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record BroadcastSignalRequest(
    @NotBlank(message = "Signal name is required")
        @Size(max = 255, message = "Signal name must not exceed 255 characters")
        String name,
    Map<String, Object> variables) {

  public BroadcastSignalRequest {
    variables = variables == null ? Map.of() : Map.copyOf(variables);
  }
}
