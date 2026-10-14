package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ElementHistoryResponse(
    Long elementInstanceKey,
    String elementId,
    String elementName,
    String elementType,
    String state,
    Instant enteredAt,
    Instant exitedAt,
    String assigneeServiceName,
    String workerInstanceId,
    Long durationMs,
    Map<String, Object> inputVariables,
    Map<String, Object> outputVariables,
    RelatedJobResponse relatedJob,
    List<UUID> relatedIncidentIds,
    UUID workerServiceId,
    String workerVersion) {

  public ElementHistoryResponse {
    inputVariables = inputVariables == null ? null : Map.copyOf(inputVariables);
    outputVariables = outputVariables == null ? Map.of() : Map.copyOf(outputVariables);
    relatedIncidentIds = relatedIncidentIds == null ? List.of() : List.copyOf(relatedIncidentIds);
  }
}
