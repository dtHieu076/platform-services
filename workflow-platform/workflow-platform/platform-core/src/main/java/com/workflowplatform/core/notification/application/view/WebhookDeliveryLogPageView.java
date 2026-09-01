package com.workflowplatform.core.notification.application.view;

import java.util.List;

public record WebhookDeliveryLogPageView(List<WebhookDeliveryLogView> items, long totalItems, int page, int pageSize) {
    public WebhookDeliveryLogPageView { items = items == null ? List.of() : List.copyOf(items); }
}
