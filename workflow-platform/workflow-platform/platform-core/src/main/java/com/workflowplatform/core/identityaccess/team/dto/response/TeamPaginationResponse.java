package com.workflowplatform.core.identityaccess.team.dto.response;

public record TeamPaginationResponse(
    int page,
    int pageSize,
    long totalItems,
    int totalPages,
    boolean hasPrevious,
    boolean hasNext) {}
