package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Map;

public record NotificationChannelConfig(Map<String, Object> value) {
    public NotificationChannelConfig {
        value = value == null ? Map.of() : Map.copyOf(value);
    }
    public static NotificationChannelConfig of(Map<String, Object> value) { return new NotificationChannelConfig(value); }
}
