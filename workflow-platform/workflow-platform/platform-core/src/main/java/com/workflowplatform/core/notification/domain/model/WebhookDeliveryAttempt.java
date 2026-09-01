package com.workflowplatform.core.notification.domain.model;

import com.workflowplatform.core.notification.domain.valueobject.NotificationPayload;
import com.workflowplatform.core.notification.domain.valueobject.WebhookEventType;
import com.workflowplatform.core.notification.domain.valueobject.WebhookTargetUrl;

public record WebhookDeliveryAttempt(WebhookTargetUrl targetUrl, WebhookEventType eventType, NotificationPayload payload, int attemptNumber) {
}
