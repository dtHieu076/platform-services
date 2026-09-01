package com.workflowplatform.core.identityaccess.team.application.query;

public record LookupTeamsQuery(String search, int limit) {
    public LookupTeamsQuery {
        limit = limit <= 0 ? 20 : Math.min(50, limit);
    }
}
