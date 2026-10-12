package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;

public record VariableHistoryResponse(
    String variableName,
    Object oldValue,
    Object newValue,
    String changeReason,
    String changedBy,
    Instant changedAt,
    Long scopeElementInstanceKey,
    String sourceElementId) {}
