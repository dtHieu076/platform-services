package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record ProcessInstanceListItemResponse(java.util.UUID id, Long zeebeProcessInstanceKey, java.util.UUID processDefinitionId, String processKey, String processName, int processVersion, String businessKey, String status, String startedByType, String startedByName, int openIncidentCount, java.time.Instant startTime, java.time.Instant endTime) {}
