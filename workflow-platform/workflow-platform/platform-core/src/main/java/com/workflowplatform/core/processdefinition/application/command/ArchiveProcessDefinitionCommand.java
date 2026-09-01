package com.workflowplatform.core.processdefinition.application.command;

import java.util.Objects;
import java.util.UUID;

public record ArchiveProcessDefinitionCommand(
        UUID processDefinitionId,
        boolean force,
        String reason,
        UUID actorId) {
    public ArchiveProcessDefinitionCommand {
        Objects.requireNonNull(processDefinitionId, "processDefinitionId is required");
        Objects.requireNonNull(reason, "reason is required");
        reason = reason.trim();
    }
}