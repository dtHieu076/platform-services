package com.workflowplatform.core.processdefinition.interfaces.rest.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProcessDefinitionDetailResponse(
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
    List<ProcessDefinitionVersionSummaryResponse> versions,
    Instant createdAt,
    Instant updatedAt,
    Instant archivedAt,
    String archivedReason) {

  public record ProcessInstanceStats(long running, long suspended, long incident, long completed) {}
}
