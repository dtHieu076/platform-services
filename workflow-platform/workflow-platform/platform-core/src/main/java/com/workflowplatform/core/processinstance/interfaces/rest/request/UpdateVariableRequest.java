package com.workflowplatform.core.processinstance.interfaces.rest.request;

public record UpdateVariableRequest(String variableName, Object newValue, Long scopeElementInstanceKey, String reason, Boolean confirm) {}
