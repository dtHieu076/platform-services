package com.workflowplatform.core.processinstance.application.query;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record GetProcessInstanceHistoryQuery(
    UUID environmentId, UUID processInstanceId, Set<UUID> scopeTeamIds, boolean isPlatformAdmin) {

  public GetProcessInstanceHistoryQuery {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(processInstanceId, "processInstanceId is required");
    scopeTeamIds = scopeTeamIds == null ? Set.of() : Set.copyOf(scopeTeamIds);
  }
}
