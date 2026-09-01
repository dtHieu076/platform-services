package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record VariableOverrideResponse(String variableName, Object newValue, java.time.Instant updatedAt) {}
