package com.workflowplatform.core.identityaccess.team.application.command;

import java.util.Objects;
import java.util.UUID;

public record UpdateTeamCommand(
        UUID teamId,
        String displayName,
        String description
) {
    public UpdateTeamCommand {
        Objects.requireNonNull(teamId, "teamId must not be null");
        Objects.requireNonNull(displayName, "displayName must not be null");
    }
}
