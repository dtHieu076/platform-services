package com.workflowplatform.core.notification.application.query;

import java.util.UUID;

public record ListWebhookDeliveryLogsQuery(String environment, UUID webhookSubscriptionId, int page, int pageSize) {
}
