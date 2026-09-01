package com.workflowplatform.core.integration.application.command;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public record RegisterServiceCommand(
        String environment,
        String name,
        String displayName,
        String description,
        UUID ownerTeamId,
        String communicationMode,
        String kafkaCommandTopic,
        String kafkaResultTopic,
        Integer maxConcurrentTasks,
        BigDecimal maxTasksPerSecond,
        UUID actorId,
        String ipAddress,
        String userAgent
) {
    public RegisterServiceCommand {
        Objects.requireNonNull(environment, "environment must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(displayName, "displayName must not be null");
    }
}
