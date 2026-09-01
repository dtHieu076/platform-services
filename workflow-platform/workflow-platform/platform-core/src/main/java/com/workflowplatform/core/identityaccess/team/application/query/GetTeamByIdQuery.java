package com.workflowplatform.core.identityaccess.team.application.query;

import java.util.Objects;
import java.util.UUID;

public record GetTeamByIdQuery(UUID teamId) {
    public GetTeamByIdQuery {
        Objects.requireNonNull(teamId, "teamId must not be null");
    }
}
