package com.workflowplatform.core.bpmnevent.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.Map;

public record PublishMessageRequest(
    @NotBlank(message = "Message name is required")
        @Size(max = 255, message = "Message name must not exceed 255 characters")
        String name,
    @Size(max = 1024, message = "Correlation key must not exceed 1024 characters")
        String correlationKey,
    @Size(max = 255, message = "Message ID must not exceed 255 characters") String messageId,
    Duration timeToLive,
    Map<String, Object> variables) {

  public PublishMessageRequest {
    variables = variables == null ? Map.of() : Map.copyOf(variables);
  }
}
