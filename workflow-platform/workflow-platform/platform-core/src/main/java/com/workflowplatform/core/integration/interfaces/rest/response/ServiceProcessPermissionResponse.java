package com.workflowplatform.core.integration.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record ServiceProcessPermissionResponse(UUID id, UUID serviceId, UUID processDefinitionId, Instant grantedAt, UUID grantedBy) {}
