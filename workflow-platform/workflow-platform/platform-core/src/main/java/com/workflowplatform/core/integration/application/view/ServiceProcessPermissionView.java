package com.workflowplatform.core.integration.application.view;

import java.time.Instant;
import java.util.UUID;

public record ServiceProcessPermissionView(UUID id, UUID serviceId, UUID processDefinitionId, Instant grantedAt, UUID grantedBy) {
}
