package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record WebhookSubscriptionId(UUID value) {
    public WebhookSubscriptionId {
        Objects.requireNonNull(value, "webhookSubscriptionId");
    }
    public static WebhookSubscriptionId of(UUID value) { return new WebhookSubscriptionId(value); }
}
