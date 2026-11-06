package com.workflowplatform.core.selfhealing.dto.request;

import java.util.Map;
import java.util.UUID;

public record UpdateErrorCatalogEntryRequest(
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
    Boolean enabled) {

  public UpdateErrorCatalogEntryRequest {
    matchConditions = matchConditions == null ? Map.of() : Map.copyOf(matchConditions);
    autoPolicy = autoPolicy == null ? Map.of() : Map.copyOf(autoPolicy);
  }
}
