package com.workflowplatform.core.selfhealing.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record FailureDetailResponse(
    UUID id,
    UUID environmentId,
    String fingerprint,
    String type,
    String status,
    String severity,
    UUID processDefinitionId,
    String processName,
    Integer processDefinitionVersion,
    String elementId,
    String elementName,
    String jobType,
    String errorCode,
    String normalizedMessage,
    List<UUID> affectedInstanceIds,
    int affectedInstanceCount,
    String classificationSource,
    Map<String, Object> diagnosis, 
    Map<String, Object> impact,
    UUID ownerTeamId,
    String ownerTeamName,
    Instant slaDeadline,
    Instant detectedAt,
    Instant triagedAt,
    Instant resolvedAt,
    Instant createdAt,
    Instant updatedAt,
    List<FindingResponse> findings,
    List<FailureTransitionResponse> transitions) {

  public FailureDetailResponse {
    affectedInstanceIds =
        affectedInstanceIds == null ? List.of() : List.copyOf(affectedInstanceIds);
    findings = findings == null ? List.of() : List.copyOf(findings);
    transitions = transitions == null ? List.of() : List.copyOf(transitions);
     diagnosis = diagnosis == null ? Map.of() : Map.copyOf(diagnosis); 
    impact = impact == null ? Map.of() : Map.copyOf(impact);
  }
}