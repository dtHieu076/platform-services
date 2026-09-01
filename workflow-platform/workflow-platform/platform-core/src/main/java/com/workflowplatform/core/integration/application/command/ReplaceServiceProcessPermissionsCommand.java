package com.workflowplatform.core.integration.application.command;

import java.util.Set;
import java.util.UUID;

public record ReplaceServiceProcessPermissionsCommand(
        String environment,
        UUID serviceId,
        Set<UUID> processDefinitionIds,
        String reason,
        UUID actorId) {
    public ReplaceServiceProcessPermissionsCommand {
        processDefinitionIds = processDefinitionIds == null ? Set.of() : Set.copyOf(processDefinitionIds);
    }
}
