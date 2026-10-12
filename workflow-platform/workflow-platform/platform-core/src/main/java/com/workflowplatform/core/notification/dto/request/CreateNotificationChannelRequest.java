package com.workflowplatform.core.notification.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record CreateNotificationChannelRequest(
    @NotBlank(message = "Name is required") @Size(max = 255) String name,
    @NotBlank(message = "Channel type is required") String type,
    Map<String, Object> config) {

  public CreateNotificationChannelRequest {
    config = config == null ? Map.of() : Map.copyOf(config);
  }
}
