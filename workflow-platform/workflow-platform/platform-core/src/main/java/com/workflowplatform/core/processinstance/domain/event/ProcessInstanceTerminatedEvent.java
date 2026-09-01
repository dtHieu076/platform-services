package com.workflowplatform.core.processinstance.domain.event;

public record ProcessInstanceTerminatedEvent(java.util.UUID processInstanceId, String reason, java.time.Instant occurredAt) {}
