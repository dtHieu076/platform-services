package com.workflowplatform.core.processdefinition.domain.event;

public record ProcessDefinitionMigrationRequestedEvent(java.util.UUID processDefinitionId, int targetVersion, java.time.Instant occurredAt) {}
