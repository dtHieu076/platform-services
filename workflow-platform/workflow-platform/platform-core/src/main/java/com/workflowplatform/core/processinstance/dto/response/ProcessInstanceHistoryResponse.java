package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProcessInstanceHistoryResponse(
    UUID instanceId,
    String processKey,
    String businessKey,
    Instant startTime,
    Instant endTime,
    String status,
    List<ElementHistoryResponse> elementHistory,
    List<VariableHistoryResponse> variableHistory,
    List<IncidentHistoryResponse> incidentHistory,
    List<AdminActionItemResponse> adminActions,
    boolean truncated) {

  public ProcessInstanceHistoryResponse {
    elementHistory = elementHistory == null ? List.of() : List.copyOf(elementHistory);
    variableHistory = variableHistory == null ? List.of() : List.copyOf(variableHistory);
    incidentHistory = incidentHistory == null ? List.of() : List.copyOf(incidentHistory);
    adminActions = adminActions == null ? List.of() : List.copyOf(adminActions);
  }
}
