package com.workflowplatform.core.notification.application.view;

import java.util.List;

public record AlertRulePageView(List<AlertRuleView> items, long totalItems, int page, int pageSize) {
    public AlertRulePageView { items = items == null ? List.of() : List.copyOf(items); }
}
