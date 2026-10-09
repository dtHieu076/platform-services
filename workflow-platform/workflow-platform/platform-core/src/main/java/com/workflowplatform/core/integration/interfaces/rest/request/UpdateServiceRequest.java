package com.workflowplatform.core.integration.interfaces.rest.request;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateServiceRequest(
    String displayName,
    String description,
    UUID ownerTeamId,
    Integer maxConcurrentTasks,
    BigDecimal maxTasksPerSecond) {}
