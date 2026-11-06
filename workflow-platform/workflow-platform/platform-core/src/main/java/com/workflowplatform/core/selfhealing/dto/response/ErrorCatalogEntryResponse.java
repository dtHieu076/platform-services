package com.workflowplatform.core.selfhealing.dto.response;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ErrorCatalogEntryResponse(
    UUID id,
    UUID environmentId,
    String code,
    UUID scopeProcessDefinitionId,
    String scopeJobType,
    Map<String, Object> matchConditions,
    String businessMeaning,
    UUID ownerId,
    String severity,
    Integer slaHours,
    String handlingPlan,
    Map<String, Object> autoPolicy,
    String source,
    String suggestionStatus,
    UUID approvedBy,
    Instant approvedAt,
    boolean enabled,
    Instant createdAt,
    Instant updatedAt) {

  public ErrorCatalogEntryResponse {
    matchConditions = matchConditions == null ? Map.of() : Map.copyOf(matchConditions);
    autoPolicy = autoPolicy == null ? Map.of() : Map.copyOf(autoPolicy);
  }
}
