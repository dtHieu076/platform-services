package com.workflowplatform.core.processinstance.domain.event;

public record ProcessInstanceElementActivatedEvent(java.util.UUID processInstanceId, Long elementInstanceKey, java.time.Instant occurredAt) {}
