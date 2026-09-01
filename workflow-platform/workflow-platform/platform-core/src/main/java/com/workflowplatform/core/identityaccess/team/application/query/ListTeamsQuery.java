package com.workflowplatform.core.identityaccess.team.application.query;

public record ListTeamsQuery(
        int page,
        int pageSize,
        String search,
        String sortBy,
        String sortDirection,
        Boolean includeDeleted
) {
    public ListTeamsQuery {
        page = Math.max(1, page);
        pageSize = pageSize <= 0 ? 20 : Math.min(100, pageSize);
        sortBy = (sortBy == null || sortBy.isBlank()) ? "created_at" : sortBy.trim();
        sortDirection = (sortDirection == null || sortDirection.isBlank()) ? "DESC" : sortDirection.trim().toUpperCase();
        includeDeleted = Boolean.TRUE.equals(includeDeleted);
    }
}
