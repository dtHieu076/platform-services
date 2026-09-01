package com.workflowplatform.core.processinstance.application.view;

public record VariableOverrideView(String variableName, Object newValue, java.time.Instant updatedAt) {}
