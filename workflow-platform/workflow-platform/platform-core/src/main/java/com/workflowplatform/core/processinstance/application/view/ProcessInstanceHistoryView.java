package com.workflowplatform.core.processinstance.application.view;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProcessInstanceHistoryView(
    UUID instanceId,
    String processKey,
    String businessKey,
    Instant startTime,
    Instant endTime,
    String status,
    List<ElementHistoryView> elementHistory,
    List<VariableHistoryView> variableHistory,
    List<IncidentHistoryView> incidentHistory,
    List<AdminActionItemView> adminActions,
    boolean truncated) {

  public ProcessInstanceHistoryView {
    elementHistory = elementHistory == null ? List.of() : List.copyOf(elementHistory);
    variableHistory = variableHistory == null ? List.of() : List.copyOf(variableHistory);
    incidentHistory = incidentHistory == null ? List.of() : List.copyOf(incidentHistory);
    adminActions = adminActions == null ? List.of() : List.copyOf(adminActions);
  }
}
