package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Objects;

public record WebhookSecret(String encryptedValue) {
    public WebhookSecret {
        Objects.requireNonNull(encryptedValue, "webhookSecret");
        if (encryptedValue.isBlank()) {
            throw new IllegalArgumentException("webhookSecret must not be blank");
        }
    }
    public static WebhookSecret encrypted(String encryptedValue) { return new WebhookSecret(encryptedValue); }
}
