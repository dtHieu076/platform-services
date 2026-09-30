package com.workflowplatform.core.identityaccess.team.interfaces.rest.response;

public record TeamPaginationResponse(
        int page,
        int pageSize,
        long totalItems,
        int totalPages,
        boolean hasPrevious,
        boolean hasNext
) {
}