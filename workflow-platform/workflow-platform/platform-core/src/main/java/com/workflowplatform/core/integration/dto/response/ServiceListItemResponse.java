package com.workflowplatform.core.integration.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ServiceListItemResponse(
    UUID id,
    String serviceId,
    String displayName,
    UUID ownerTeamId,
    String ownerTeamName,
    String communicationMode,
    String lifecycleStatus,
    Instant lastHeartbeatAt,
    String connectionStatus,
    Long activeWorkerCount) {}
