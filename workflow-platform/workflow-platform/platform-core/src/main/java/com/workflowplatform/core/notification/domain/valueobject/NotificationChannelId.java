package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record NotificationChannelId(UUID value) {
    public NotificationChannelId {
        Objects.requireNonNull(value, "notificationChannelId");
    }
    public static NotificationChannelId of(UUID value) { return new NotificationChannelId(value); }
}
