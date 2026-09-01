package com.workflowplatform.core.notification.domain.event;

import java.time.Instant;
import java.util.UUID;

public record WebhookDeliverySucceededEvent(UUID environmentId, UUID resourceId, Instant occurredAt) {
}
