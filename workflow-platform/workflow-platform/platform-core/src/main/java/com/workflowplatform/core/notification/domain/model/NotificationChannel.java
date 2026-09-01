package com.workflowplatform.core.notification.domain.model;

import com.workflowplatform.core.notification.domain.valueobject.NotificationChannelConfig;
import com.workflowplatform.core.notification.domain.valueobject.NotificationChannelId;
import com.workflowplatform.core.notification.domain.valueobject.NotificationChannelType;
import java.time.Instant;
import java.util.UUID;

public record NotificationChannel(
        NotificationChannelId id,
        UUID environmentId,
        String name,
        NotificationChannelType type,
        NotificationChannelConfig config,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt) {
}
