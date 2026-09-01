package com.workflowplatform.core.identityaccess.team.application.command;

import java.util.Objects;

public record CreateTeamCommand(
        String name,
        String displayName,
        String description
) {
    public CreateTeamCommand {
        Objects.requireNonNull(displayName, "displayName must not be null");
    }
}
