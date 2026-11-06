package com.workflowplatform.core.selfhealing.dto.response;

import java.time.Instant;
import java.util.UUID;

public record CatalogSuggestionResponse(
    UUID id,
    UUID environmentId,
    String code,
    String scopeJobType,
    UUID scopeProcessDefinitionId,
    String businessMeaning,
    String severity,
    Instant createdAt) {}
