package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;

public record ProcessInstanceVariableResponse(
    String variableName,
    Object currentValue,
    Long scopeElementInstanceKey,
    Instant updatedAt,
    String category) {}
