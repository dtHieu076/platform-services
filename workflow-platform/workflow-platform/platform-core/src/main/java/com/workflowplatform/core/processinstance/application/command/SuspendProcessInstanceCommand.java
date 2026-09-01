package com.workflowplatform.core.processinstance.application.command;

public record SuspendProcessInstanceCommand(java.util.UUID environmentId, java.util.UUID processInstanceId, java.util.UUID actorId) {}
