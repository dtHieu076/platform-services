package com.workflowplatform.core.processdefinition.application.command;

public record ChangeProcessOwnerCommand(java.util.UUID processDefinitionId, java.util.UUID ownerTeamId, java.util.UUID actorId) {}
