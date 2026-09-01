package com.workflowplatform.core.processinstance.domain.event;

public record ProcessInstanceElementCompletedEvent(java.util.UUID processInstanceId, Long elementInstanceKey, java.time.Instant occurredAt) {}
