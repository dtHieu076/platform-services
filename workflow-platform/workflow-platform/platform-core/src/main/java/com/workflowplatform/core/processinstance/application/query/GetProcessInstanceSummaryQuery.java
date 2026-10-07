package com.workflowplatform.core.processinstance.application.query;

import java.util.Set;
import java.util.UUID;

public record GetProcessInstanceSummaryQuery(
    UUID environmentId, UUID processInstanceId, Set<UUID> scopeTeamIds, boolean isPlatformAdmin) {
  public GetProcessInstanceSummaryQuery {
    scopeTeamIds = scopeTeamIds == null ? Set.of() : Set.copyOf(scopeTeamIds);
  }
}
