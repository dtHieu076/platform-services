package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Locale;
import java.util.Set;

public record NotificationChannelType(String value) {
    private static final Set<String> ALLOWED = Set.of("EMAIL", "SLACK", "WEBHOOK");
    public NotificationChannelType {
        value = value == null ? null : value.trim().toUpperCase(Locale.ROOT);
        if (value == null || !ALLOWED.contains(value)) {
            throw new IllegalArgumentException("invalid notification channel type");
        }
    }
    public static NotificationChannelType of(String value) { return new NotificationChannelType(value); }
}
