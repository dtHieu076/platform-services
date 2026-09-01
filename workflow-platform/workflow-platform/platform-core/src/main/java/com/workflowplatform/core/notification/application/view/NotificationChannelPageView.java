package com.workflowplatform.core.notification.application.view;

import java.util.List;

public record NotificationChannelPageView(List<NotificationChannelView> items, long totalItems, int page, int pageSize) {
    public NotificationChannelPageView { items = items == null ? List.of() : List.copyOf(items); }
}
