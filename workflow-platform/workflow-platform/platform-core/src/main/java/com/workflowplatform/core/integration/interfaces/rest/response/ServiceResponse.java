package com.workflowplatform.core.integration.interfaces.rest.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ServiceResponse(
        UUID id,
        UUID environmentId,
        String name,
        String displayName,
        String description,
        UUID ownerTeamId,
        String status,
        String communicationMode,
        String kafkaCommandTopic,
        String kafkaResultTopic,
        Integer maxConcurrentTasks,
        BigDecimal maxTasksPerSecond,
        Instant lastHeartbeatAt,
        String connectionStatus,
        Instant createdAt,
        Instant updatedAt
) {}
