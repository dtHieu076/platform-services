package com.workflowplatform.core.notification.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WebhookSubscriptionResponse(
    UUID id, String targetUrl, List<String> eventTypes, Boolean active, Instant createdAt) {

  public WebhookSubscriptionResponse {
    eventTypes = eventTypes == null ? List.of() : List.copyOf(eventTypes);
  }
}
