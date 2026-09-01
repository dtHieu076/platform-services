package com.workflowplatform.core.processinstance.domain.event;

public record ProcessInstanceTokenMovedEvent(java.util.UUID processInstanceId, String fromElementId, String toElementId, java.time.Instant occurredAt) {}
