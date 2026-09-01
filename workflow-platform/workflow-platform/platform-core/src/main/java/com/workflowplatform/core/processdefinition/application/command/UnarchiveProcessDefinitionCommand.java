package com.workflowplatform.core.processdefinition.application.command;

import java.util.Objects;
import java.util.UUID;

public record UnarchiveProcessDefinitionCommand(
        UUID processDefinitionId,
        String reason,
        UUID actorId) {
    public UnarchiveProcessDefinitionCommand {
        Objects.requireNonNull(processDefinitionId, "processDefinitionId is required");
        Objects.requireNonNull(reason, "reason is required");
        reason = reason.trim();
    }
}