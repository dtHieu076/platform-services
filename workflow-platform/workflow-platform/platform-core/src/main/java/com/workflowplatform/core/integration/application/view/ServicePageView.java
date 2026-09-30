package com.workflowplatform.core.integration.application.view;

import java.util.List;

public record ServicePageView(List<ServiceListItemView> items, long totalItems, int page, int pageSize) {
    public ServicePageView {
        items = items == null ? List.of() : List.copyOf(items);
    }
}