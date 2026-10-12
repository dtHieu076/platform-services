package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ProcessInstanceResponse(
    UUID id,
    Long zeebeProcessInstanceKey,
    UUID processDefinitionId,
    String processKey,
    int processVersion,
    String businessKey,
    String status,
    String startedByType,
    Instant startTime,
    Instant endTime) {}
