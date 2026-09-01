package com.workflowplatform.core.notification.application.query;

public record ListWebhookSubscriptionsQuery(String environment, int page, int pageSize) {
}
