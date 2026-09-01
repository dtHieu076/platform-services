package com.workflowplatform.core.job.application.view;

import java.util.List;

public record JobPageView(List<JobListItemView> items, long totalItems, int page, int pageSize) {

    public JobPageView {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
