package com.workflowplatform.core.processdefinition.domain.event;

public record ProcessDefinitionOwnerChangedEvent(java.util.UUID processDefinitionId, java.util.UUID ownerTeamId, java.time.Instant occurredAt) {}
