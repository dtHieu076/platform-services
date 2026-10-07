package com.workflowplatform.core.processinstance.application.query;

import java.util.Set;
import java.util.UUID;

public record StreamProcessInstanceBpmnQuery(
    UUID environmentId, UUID processInstanceId, Set<UUID> scopeTeamIds, boolean isPlatformAdmin) {
  public StreamProcessInstanceBpmnQuery {
    scopeTeamIds = scopeTeamIds == null ? Set.of() : Set.copyOf(scopeTeamIds);
  }
}
