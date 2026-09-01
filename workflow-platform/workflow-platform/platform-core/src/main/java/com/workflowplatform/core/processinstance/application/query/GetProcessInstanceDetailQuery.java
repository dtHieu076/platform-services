package com.workflowplatform.core.processinstance.application.query;

public record GetProcessInstanceDetailQuery(java.util.UUID environmentId, java.util.UUID processInstanceId, boolean includeVariables, boolean includeActiveElements) {}
