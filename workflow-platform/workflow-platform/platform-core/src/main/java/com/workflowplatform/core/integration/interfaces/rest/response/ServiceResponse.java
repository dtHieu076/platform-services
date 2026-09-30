package com.workflowplatform.core.integration.interfaces.rest.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ServiceResponse(
        UUID id,
        String serviceId,
        String displayName,
        String description,
        UUID ownerTeamId,
        String communicationMode,
        TransportConfiguration transportConfiguration,
        LoadLimits loadLimits,
        String lifecycleStatus,
        String connectionStatus,
        Instant createdAt,
        Instant updatedAt
) {

    public record TransportConfiguration(
            String commandTopic,
            String resultTopic
    ) {
    }

    public record LoadLimits(
            Integer maxConcurrentTasks,
            BigDecimal maxTasksPerSecond
    ) {
    }
}