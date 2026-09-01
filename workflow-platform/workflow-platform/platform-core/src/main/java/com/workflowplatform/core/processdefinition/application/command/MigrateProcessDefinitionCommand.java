package com.workflowplatform.core.processdefinition.application.command;

public record MigrateProcessDefinitionCommand(java.util.UUID processDefinitionId, int targetVersion, boolean confirmed, String reason, java.util.UUID actorId) {}
