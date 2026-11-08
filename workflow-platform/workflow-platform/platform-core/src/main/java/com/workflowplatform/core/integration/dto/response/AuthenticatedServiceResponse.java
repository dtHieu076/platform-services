package com.workflowplatform.core.integration.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record AuthenticatedServiceResponse(
    UUID serviceId,
    String serviceName,
    UUID environmentId,
    UUID organizationId,
    UUID ownerTeamId,
    Integer maxConcurrentTasks,
    BigDecimal maxTasksPerSecond) {}