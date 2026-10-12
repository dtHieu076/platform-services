package com.workflowplatform.core.processinstance.dto.request;

public record UpdateVariableRequest(
    String variableName,
    Object newValue,
    Long scopeElementInstanceKey,
    String reason,
    Boolean confirm) {}
