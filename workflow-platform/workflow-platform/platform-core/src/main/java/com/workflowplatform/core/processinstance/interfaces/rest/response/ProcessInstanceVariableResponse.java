package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record ProcessInstanceVariableResponse(String variableName, Object value, Long scopeElementInstanceKey, java.time.Instant updatedAt) {}
