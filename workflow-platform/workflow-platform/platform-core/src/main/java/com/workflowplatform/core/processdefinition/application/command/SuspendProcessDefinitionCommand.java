package com.workflowplatform.core.processdefinition.application.command;

import java.util.Objects;
import java.util.UUID;

public record SuspendProcessDefinitionCommand(
        UUID processDefinitionId,
        Boolean suspendRunningInstances,
        String reason,
        UUID actorId) {
    public SuspendProcessDefinitionCommand {
        Objects.requireNonNull(processDefinitionId, "processDefinitionId is required");
        Objects.requireNonNull(reason, "reason is required");
        reason = reason.trim();
        suspendRunningInstances = Boolean.TRUE.equals(suspendRunningInstances);
    }
}