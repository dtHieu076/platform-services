package com.workflowplatform.core.processinstance.application.view;

public record ProcessInstanceVariableView(
    String variableName,
    Object currentValue,
    Long scopeElementInstanceKey,
    java.time.Instant updatedAt) {}
