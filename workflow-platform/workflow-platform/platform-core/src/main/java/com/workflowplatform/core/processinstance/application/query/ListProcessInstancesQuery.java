package com.workflowplatform.core.processinstance.application.query;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record ListProcessInstancesQuery(
    UUID environmentId,
    int page,
    int pageSize,
    List<String> statuses,
    UUID processDefinitionId,
    String processKey,
    String businessKey,
    UUID startedByServiceId,
    Instant startedAfter,
    Instant startedBefore,
    Boolean hasIncident,
    String sortBy,
    String sortDir,
    Set<UUID> scopeTeamIds,
    boolean isPlatformAdmin) {
  public ListProcessInstancesQuery {
    statuses = statuses == null ? List.of() : List.copyOf(statuses);
    scopeTeamIds = scopeTeamIds == null ? Set.of() : Set.copyOf(scopeTeamIds);
  }
}
