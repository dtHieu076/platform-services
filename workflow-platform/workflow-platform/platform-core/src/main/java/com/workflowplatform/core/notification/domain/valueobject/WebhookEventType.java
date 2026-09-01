package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Objects;

public record WebhookEventType(String value) {
    public WebhookEventType {
        Objects.requireNonNull(value, "eventType");
        value = value.trim();
        if (value.isBlank() || value.length() > 255) {
            throw new IllegalArgumentException("invalid webhook eventType");
        }
    }
    public static WebhookEventType of(String value) { return new WebhookEventType(value); }
}
