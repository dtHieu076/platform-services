package com.workflowplatform.core.notification.dto.response;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record WebhookDeliveryLogResponse(
    UUID id,
    UUID webhookSubscriptionId,
    String eventType,
    String status,
    Integer attemptCount,
    String errorMessage,
    Map<String, Object> payload,
    Instant deliveredAt) {

  public WebhookDeliveryLogResponse {
    payload = payload == null ? Map.of() : Map.copyOf(payload);
  }
}
