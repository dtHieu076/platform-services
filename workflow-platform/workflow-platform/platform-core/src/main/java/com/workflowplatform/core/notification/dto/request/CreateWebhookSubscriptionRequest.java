package com.workflowplatform.core.notification.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;

public record CreateWebhookSubscriptionRequest(
    @NotBlank(message = "Target URL is required") String targetUrl,
    List<String> eventTypes,
    String description,
    UUID scopeProcessDefinitionId) {

  public CreateWebhookSubscriptionRequest {
    eventTypes = eventTypes == null ? List.of() : List.copyOf(eventTypes);
  }
}
