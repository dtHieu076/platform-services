package com.workflowplatform.core.integration.application.query;

import java.util.UUID;

public record ListServicesQuery(
        UUID environmentId,
                int page,
        int pageSize,
        String search,
        UUID ownerTeamId,
        String status,
        String connectionStatus) {
}