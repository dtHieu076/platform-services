package com.workflowplatform.core.integration.application.command;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public record RegisterServiceCommand(
        String environment,
        String serviceId,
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
        Objects.requireNonNull(serviceId, "serviceId must not be null");
        Objects.requireNonNull(displayName, "displayName must not be null");
        Objects.requireNonNull(description, "description must not be null");
        Objects.requireNonNull(ownerTeamId, "ownerTeamId must not be null");
        Objects.requireNonNull(communicationMode, "communicationMode must not be null");
        Objects.requireNonNull(maxConcurrentTasks, "maxConcurrentTasks must not be null");
        Objects.requireNonNull(maxTasksPerSecond, "maxTasksPerSecond must not be null");

        environment = environment.trim();
        serviceId = serviceId.trim().toLowerCase();
        displayName = displayName.trim();
        description = description.trim();
        communicationMode = communicationMode.trim().toLowerCase();

        kafkaCommandTopic = normalize(kafkaCommandTopic);
        kafkaResultTopic = normalize(kafkaResultTopic);
        ipAddress = normalize(ipAddress);
        userAgent = normalize(userAgent);
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}