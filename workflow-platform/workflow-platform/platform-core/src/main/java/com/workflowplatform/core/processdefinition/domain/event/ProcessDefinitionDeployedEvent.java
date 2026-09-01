package com.workflowplatform.core.processdefinition.domain.event;

public record ProcessDefinitionDeployedEvent(java.util.UUID processDefinitionId, int versionNumber, java.time.Instant occurredAt) {}
