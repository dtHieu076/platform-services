package com.workflowplatform.core.processinstance.interfaces.rest.response;

import java.time.Instant;

public record ProcessInstanceVariableResponse(
    String variableName, Object currentValue, Long scopeElementInstanceKey, Instant updatedAt) {}
