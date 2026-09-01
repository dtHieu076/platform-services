package com.workflowplatform.core.processdefinition.application.view;

import java.util.List;

/**
 * View DTO bọc danh sách dữ liệu có phân trang.
 */
public record ProcessDefinitionPageView(
        List<ProcessDefinitionView> items,
        long totalItems,
        int page,
        int pageSize
) {
    public ProcessDefinitionPageView {
        items = items == null ? List.of() : List.copyOf(items);
        page = Math.max(1, page);
        pageSize = pageSize <= 0 ? 20 : pageSize;
    }
}