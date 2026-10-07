package com.workflowplatform.core.processinstance.interfaces.rest.response;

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
    List<UUID> relatedIncidentIds) {}
