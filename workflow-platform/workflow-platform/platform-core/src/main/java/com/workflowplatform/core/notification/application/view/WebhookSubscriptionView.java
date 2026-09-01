package com.workflowplatform.core.notification.application.view;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WebhookSubscriptionView(UUID id, String targetUrl, List<String> eventTypes, Boolean active, Instant createdAt) {
    public WebhookSubscriptionView { eventTypes = eventTypes == null ? List.of() : List.copyOf(eventTypes); }
}
