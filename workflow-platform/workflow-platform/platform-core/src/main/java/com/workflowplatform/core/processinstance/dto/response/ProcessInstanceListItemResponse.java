package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ProcessInstanceListItemResponse(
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
    int openIncidentCount,
    Instant startTime,
    Instant endTime) {}
