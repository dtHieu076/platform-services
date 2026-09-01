package com.workflowplatform.core.processdefinition.application.command;

import java.util.Objects;
import java.util.UUID;

public record ActivateProcessDefinitionCommand(
        UUID processDefinitionId,
        String reason,
        UUID actorId) {
    public ActivateProcessDefinitionCommand {
        Objects.requireNonNull(processDefinitionId, "processDefinitionId is required");
        reason = (reason == null) ? "" : reason.trim();
    }
}