package com.workflowplatform.core.identityaccess.team.application.query;

import java.util.Objects;
import java.util.UUID;

public record GetTeamOwnershipSummaryQuery(UUID teamId) {
    public GetTeamOwnershipSummaryQuery {
        Objects.requireNonNull(teamId, "teamId must not be null");
    }
}
