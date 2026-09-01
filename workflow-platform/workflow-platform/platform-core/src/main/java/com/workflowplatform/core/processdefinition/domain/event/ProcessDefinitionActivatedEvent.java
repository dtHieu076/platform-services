package com.workflowplatform.core.processdefinition.domain.event;

public record ProcessDefinitionActivatedEvent(
    java.util.UUID processDefinitionId, 
    java.time.Instant occurredAt
) {}
