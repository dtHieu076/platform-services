package com.workflowplatform.core.processdefinition.domain.event;

public record ProcessDefinitionUnarchivedEvent(java.util.UUID processDefinitionId, java.time.Instant occurredAt) {}
