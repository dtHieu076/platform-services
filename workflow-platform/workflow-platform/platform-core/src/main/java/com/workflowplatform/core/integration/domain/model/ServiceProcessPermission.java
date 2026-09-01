package com.workflowplatform.core.integration.domain.model;

import java.time.Instant;
import java.util.UUID;

public record ServiceProcessPermission(UUID id, UUID serviceId, UUID processDefinitionId, Instant grantedAt, UUID grantedBy) {
    public static ServiceProcessPermission grant(UUID serviceId, UUID processDefinitionId, UUID grantedBy, Instant now) {
        return new ServiceProcessPermission(UUID.randomUUID(), serviceId, processDefinitionId, now, grantedBy);
    }
}
