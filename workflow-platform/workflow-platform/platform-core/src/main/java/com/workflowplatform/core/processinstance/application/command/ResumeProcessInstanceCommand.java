package com.workflowplatform.core.processinstance.application.command;

public record ResumeProcessInstanceCommand(java.util.UUID environmentId, java.util.UUID processInstanceId, java.util.UUID actorId) {}
