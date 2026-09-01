package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record WebhookDeliveryLogId(UUID value) {
    public WebhookDeliveryLogId {
        Objects.requireNonNull(value, "webhookDeliveryLogId");
    }
    public static WebhookDeliveryLogId of(UUID value) { return new WebhookDeliveryLogId(value); }
}
