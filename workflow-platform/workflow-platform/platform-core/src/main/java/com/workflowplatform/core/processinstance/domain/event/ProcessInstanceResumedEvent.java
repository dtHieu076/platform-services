package com.workflowplatform.core.processinstance.domain.event;

public record ProcessInstanceResumedEvent(java.util.UUID processInstanceId, java.time.Instant occurredAt) {}
