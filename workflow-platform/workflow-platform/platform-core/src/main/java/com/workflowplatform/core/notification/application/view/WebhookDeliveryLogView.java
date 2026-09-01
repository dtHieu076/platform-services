package com.workflowplatform.core.notification.application.view;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record WebhookDeliveryLogView(UUID id, UUID webhookSubscriptionId, String eventType, String status,
        Integer attemptCount, String errorMessage, Map<String, Object> payload, Instant deliveredAt) {
    public WebhookDeliveryLogView { payload = payload == null ? Map.of() : Map.copyOf(payload); }
}
