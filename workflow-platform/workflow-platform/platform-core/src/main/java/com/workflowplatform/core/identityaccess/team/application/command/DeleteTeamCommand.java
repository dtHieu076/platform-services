package com.workflowplatform.core.identityaccess.team.application.command;

import java.util.Objects;
import java.util.UUID;

public record DeleteTeamCommand(
        UUID teamId,
        String reason,
        boolean confirmRisk,
        String slugConfirmation
) {
    public DeleteTeamCommand {
        Objects.requireNonNull(teamId, "teamId must not be null");
    }
}
