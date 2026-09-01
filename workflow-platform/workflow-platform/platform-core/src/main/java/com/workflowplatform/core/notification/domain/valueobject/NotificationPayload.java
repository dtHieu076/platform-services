package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Map;

public record NotificationPayload(Map<String, Object> value) {
    public NotificationPayload {
        value = value == null ? Map.of() : Map.copyOf(value);
    }
    public static NotificationPayload of(Map<String, Object> value) { return new NotificationPayload(value); }
}
