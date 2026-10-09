package com.workflowplatform.core.processinstance.application.command;

public record UpdateProcessInstanceVariableCommand(
    java.util.UUID environmentId,
    java.util.UUID processInstanceId,
    String variableName,
    Object newValue,
    Long scopeElementInstanceKey,
    String reason,
    Boolean confirm,
    java.util.UUID actorId) {}
