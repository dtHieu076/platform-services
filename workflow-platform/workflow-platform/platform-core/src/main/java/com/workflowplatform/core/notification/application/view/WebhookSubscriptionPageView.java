package com.workflowplatform.core.notification.application.view;

import java.util.List;

public record WebhookSubscriptionPageView(List<WebhookSubscriptionView> items, long totalItems, int page, int pageSize) {
    public WebhookSubscriptionPageView { items = items == null ? List.of() : List.copyOf(items); }
}
