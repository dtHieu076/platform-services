package com.workflowplatform.core.processdefinition.application.command;

public record UpdateProcessMetadataCommand(java.util.UUID processDefinitionId, String description, java.util.List<String> tags, java.util.UUID actorId) {}
