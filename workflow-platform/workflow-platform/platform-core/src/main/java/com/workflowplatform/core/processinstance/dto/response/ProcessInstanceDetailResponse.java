package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProcessInstanceDetailResponse(
    UUID id,
    Long zeebeProcessInstanceKey,
    UUID processDefinitionId,
    String processKey,
    String processName,
    int processVersion,
    String businessKey,
    String status,
    String startedByType,
    String startedByName,
    Instant startTime,
    Instant endTime,
    String terminateReason,
    List<ProcessInstanceElementResponse> activeElements,
    List<ProcessInstanceVariableResponse> variables,
    List<ProcessInstanceJobResponse> activeJobs,
    List<ProcessInstanceIncidentResponse> openIncidents) {

  public ProcessInstanceDetailResponse {
    activeElements = activeElements == null ? List.of() : List.copyOf(activeElements);
    variables = variables == null ? List.of() : List.copyOf(variables);
    activeJobs = activeJobs == null ? List.of() : List.copyOf(activeJobs);
    openIncidents = openIncidents == null ? List.of() : List.copyOf(openIncidents);
  }
}
