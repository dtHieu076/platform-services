package com.workflowplatform.core.integration.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ServiceProcessPermissionResponse(
    UUID id,
    UUID serviceId,
    UUID processDefinitionId,
    String processDefinitionName,
    String processDefinitionKey,
    Integer processDefinitionVersion,
    String processDefinitionStatus,
    Instant grantedAt,
    UUID grantedBy,
    String grantedByName) {}
