package com.workflowplatform.core.identityaccess.team.application.view;

public record TeamPaginationView(
        int page,
        int pageSize,
        long totalItems,
        int totalPages,
        boolean hasPrevious,
        boolean hasNext
) {
}