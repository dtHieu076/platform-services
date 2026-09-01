package com.workflowplatform.core.processdefinition.domain.event;

public record ProcessDefinitionArchivedEvent(java.util.UUID processDefinitionId, java.util.UUID actorId, java.time.Instant occurredAt) {}
