package com.workflowplatform.core.notification.application.view;

import java.time.Instant;
import java.util.UUID;

public record NotificationChannelView(UUID id, String name, String type, Instant createdAt) {
}
