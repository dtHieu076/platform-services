package com.workflowplatform.core.processinstance.application.command;

public record TerminateProcessInstanceCommand(
    java.util.UUID environmentId,
    java.util.UUID processInstanceId,
    String reason,
    Boolean notifyActiveWorkers,
    Boolean confirm,
    java.util.UUID actorId) {}
