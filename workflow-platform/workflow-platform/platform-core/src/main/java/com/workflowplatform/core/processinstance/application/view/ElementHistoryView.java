package com.workflowplatform.core.processinstance.application.view;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ElementHistoryView(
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
    RelatedJobView relatedJob,
    List<UUID> relatedIncidentIds) {

  public ElementHistoryView {
    inputVariables = inputVariables == null ? null : Map.copyOf(inputVariables);
    outputVariables = outputVariables == null ? Map.of() : Map.copyOf(outputVariables);
    relatedIncidentIds = relatedIncidentIds == null ? List.of() : List.copyOf(relatedIncidentIds);
  }
}
