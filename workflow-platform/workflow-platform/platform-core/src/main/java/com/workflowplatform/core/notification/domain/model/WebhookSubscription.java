package com.workflowplatform.core.notification.domain.model;

import com.workflowplatform.core.notification.domain.valueobject.WebhookEventType;
import com.workflowplatform.core.notification.domain.valueobject.WebhookSecret;
import com.workflowplatform.core.notification.domain.valueobject.WebhookSubscriptionId;
import com.workflowplatform.core.notification.domain.valueobject.WebhookTargetUrl;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WebhookSubscription(
        WebhookSubscriptionId id,
        UUID environmentId,
        WebhookTargetUrl targetUrl,
        List<WebhookEventType> eventTypes,
        String description,
        UUID scopeProcessDefinitionId,
        WebhookSecret secret,
        boolean active,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt) {
    public WebhookSubscription {
        eventTypes = eventTypes == null ? List.of() : List.copyOf(eventTypes);
    }
}
