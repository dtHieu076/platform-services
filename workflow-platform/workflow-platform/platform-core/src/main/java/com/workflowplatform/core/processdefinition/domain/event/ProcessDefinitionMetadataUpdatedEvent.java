package com.workflowplatform.core.processdefinition.domain.event;

public record ProcessDefinitionMetadataUpdatedEvent(java.util.UUID processDefinitionId, java.time.Instant occurredAt) {}
