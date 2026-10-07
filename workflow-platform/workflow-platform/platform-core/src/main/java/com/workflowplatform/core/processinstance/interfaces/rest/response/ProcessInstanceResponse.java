package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record ProcessInstanceResponse(
    java.util.UUID id,
    Long zeebeProcessInstanceKey,
    java.util.UUID processDefinitionId,
    String processKey,
    int processVersion,
    String businessKey,
    String status,
    String startedByType,
    java.time.Instant startTime,
    java.time.Instant endTime) {}
