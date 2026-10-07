package com.workflowplatform.core.processinstance.interfaces.rest.response;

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
    boolean truncated) {}
