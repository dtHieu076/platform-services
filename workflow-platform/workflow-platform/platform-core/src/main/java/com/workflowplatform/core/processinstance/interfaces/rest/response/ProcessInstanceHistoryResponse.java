package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record ProcessInstanceHistoryResponse(java.util.UUID instanceId, String processKey, String businessKey, java.time.Instant startTime, java.time.Instant endTime, String status, java.util.List<ProcessInstanceElementResponse> elementHistory, java.util.List<ProcessInstanceVariableResponse> variableHistory, java.util.List<ProcessInstanceIncidentResponse> incidentHistory, java.util.List<String> adminActions) {}
