package com.workflowplatform.core.integration.application.command;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateServiceCommand(
        String environment,
        UUID serviceId,
        String displayName,
        String description,
        UUID ownerTeamId,
        Integer maxConcurrentTasks,
        BigDecimal maxTasksPerSecond,
        UUID actorId) {
}
