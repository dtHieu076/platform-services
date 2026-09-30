package com.workflowplatform.core.integration.application.view;

import java.time.Instant;
import java.util.UUID;

public record ServiceListItemView(
        UUID id,
        String serviceId,
        String displayName,
        UUID ownerTeamId,
        String ownerTeamName,
        String communicationMode,
        String lifecycleStatus,
        Instant lastHeartbeatAt,
        String connectionStatus,
        Long activeWorkerCount
) {
}