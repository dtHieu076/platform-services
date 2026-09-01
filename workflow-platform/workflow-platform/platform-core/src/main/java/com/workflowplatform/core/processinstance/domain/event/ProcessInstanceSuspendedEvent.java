package com.workflowplatform.core.processinstance.domain.event;

public record ProcessInstanceSuspendedEvent(java.util.UUID processInstanceId, java.time.Instant occurredAt) {}
