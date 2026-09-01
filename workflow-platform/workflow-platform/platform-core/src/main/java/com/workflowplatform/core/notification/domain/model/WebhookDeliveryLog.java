package com.workflowplatform.core.notification.domain.model;

import com.workflowplatform.core.notification.domain.valueobject.NotificationPayload;
import com.workflowplatform.core.notification.domain.valueobject.WebhookDeliveryLogId;
import com.workflowplatform.core.notification.domain.valueobject.WebhookDeliveryStatus;
import com.workflowplatform.core.notification.domain.valueobject.WebhookEventType;
import com.workflowplatform.core.notification.domain.valueobject.WebhookSubscriptionId;
import java.time.Instant;
import java.util.UUID;

public record WebhookDeliveryLog(
        WebhookDeliveryLogId id,
        UUID environmentId,
        WebhookSubscriptionId webhookSubscriptionId,
        WebhookEventType eventType,
        NotificationPayload payload,
        WebhookDeliveryStatus status,
        Integer attemptCount,
        String errorMessage,
        Instant deliveredAt) {
}
