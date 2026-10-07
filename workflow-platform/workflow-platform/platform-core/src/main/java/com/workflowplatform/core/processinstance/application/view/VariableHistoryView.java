package com.workflowplatform.core.processinstance.application.view;

import java.time.Instant;

public record VariableHistoryView(
    String variableName,
    Object oldValue,
    Object newValue,
    String changeReason,
    String changedBy,
    Instant changedAt,
    Long scopeElementInstanceKey,
    String sourceElementId) {
}