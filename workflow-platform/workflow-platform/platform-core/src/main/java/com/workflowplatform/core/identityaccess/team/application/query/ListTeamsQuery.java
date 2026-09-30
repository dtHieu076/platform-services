package com.workflowplatform.core.identityaccess.team.application.query;

public record ListTeamsQuery(
        int page,
        int pageSize,
        String search,
        TeamLifecycleStatus status,
        TeamSortField sortBy,
        TeamSortDirection sortDir
) {
}