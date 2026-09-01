package com.workflowplatform.core.processdefinition.domain.event;

public record ProcessDefinitionSuspendedEvent(java.util.UUID processDefinitionId, java.time.Instant occurredAt) {}
