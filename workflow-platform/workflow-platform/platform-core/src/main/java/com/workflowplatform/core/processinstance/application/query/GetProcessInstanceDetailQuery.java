package com.workflowplatform.core.processinstance.application.query;

import java.util.Set;
import java.util.UUID;

public record GetProcessInstanceDetailQuery(
    UUID environmentId,
    UUID processInstanceId,
    boolean includeVariables,
    boolean includeActiveElements,
    Set<UUID> scopeTeamIds,
    boolean isPlatformAdmin) {
  public GetProcessInstanceDetailQuery {
    scopeTeamIds = scopeTeamIds == null ? Set.of() : Set.copyOf(scopeTeamIds);
  }
}
