package com.workflowplatform.core.notification.dto.response;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AlertNotificationResponse(
    UUID id, UUID alertRuleId, Map<String, Object> payload, Instant triggeredAt) {

  public AlertNotificationResponse {
    payload = payload == null ? Map.of() : Map.copyOf(payload);
  }
}
