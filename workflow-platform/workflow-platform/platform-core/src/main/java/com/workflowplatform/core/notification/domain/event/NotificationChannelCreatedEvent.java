package com.workflowplatform.core.notification.domain.event;

import java.time.Instant;
import java.util.UUID;

public record NotificationChannelCreatedEvent(UUID environmentId, UUID resourceId, Instant occurredAt) {
}
