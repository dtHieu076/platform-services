package com.workflowplatform.core.processdefinition.application.view;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProcessDefinitionDetailView(
    UUID id,
    String bpmnProcessId,
    String name,
    String description,
    String status,
    int latestVersion,
    UUID ownerTeamId,
    String ownerTeamName,
    List<String> tags,
    ProcessInstanceStats instanceStats,
    List<ProcessDefinitionVersionSummaryView> versions,
    Instant createdAt,
    Instant updatedAt,
    Instant archivedAt,
    String archivedReason) {

  public ProcessDefinitionDetailView {
    tags = tags == null ? List.of() : List.copyOf(tags);
    versions = versions == null ? List.of() : List.copyOf(versions);
    instanceStats = instanceStats == null ? ProcessInstanceStats.EMPTY : instanceStats;
  }

  public record ProcessInstanceStats(long running, long suspended, long incident, long completed) {

    public static final ProcessInstanceStats EMPTY = new ProcessInstanceStats(0L, 0L, 0L, 0L);
  }
}
