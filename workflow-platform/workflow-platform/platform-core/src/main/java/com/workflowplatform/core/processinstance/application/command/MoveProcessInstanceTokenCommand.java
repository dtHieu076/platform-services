package com.workflowplatform.core.processinstance.application.command;

public record MoveProcessInstanceTokenCommand(
    java.util.UUID environmentId,
    java.util.UUID processInstanceId,
    Long fromElementInstanceKey,
    String fromElementId,
    String toElementId,
    Boolean cancelCurrentToken,
    String reason,
    Boolean confirm,
    java.util.UUID actorId) {}
