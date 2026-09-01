package com.workflowplatform.core.processinstance.domain.event;

public record ProcessInstanceStartedEvent(java.util.UUID processInstanceId, Long zeebeProcessInstanceKey, java.time.Instant occurredAt) {}
