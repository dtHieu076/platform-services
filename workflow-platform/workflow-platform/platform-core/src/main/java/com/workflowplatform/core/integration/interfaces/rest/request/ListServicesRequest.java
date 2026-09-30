package com.workflowplatform.core.integration.interfaces.rest.request;

import java.util.UUID;

public record ListServicesRequest(
        Integer page,
        Integer pageSize,
        String search,
        String status,
        UUID ownerTeamId,
        String connectionStatus
) {
}