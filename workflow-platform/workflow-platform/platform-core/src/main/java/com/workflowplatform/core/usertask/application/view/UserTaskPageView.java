package com.workflowplatform.core.usertask.application.view;

import java.util.List;

public record UserTaskPageView(List<UserTaskListItemView> items, long totalItems, int page, int pageSize) {
    public UserTaskPageView {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
