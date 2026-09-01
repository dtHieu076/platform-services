package com.workflowplatform.core.topic.application.view;

import java.util.List;

public record TopicPageView(List<TopicListItemView> items, long totalItems, int page, int pageSize) {
    public TopicPageView {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
