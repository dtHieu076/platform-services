package com.workflowplatform.core.processinstance.domain.event;

public record ProcessInstanceVariableUpdatedEvent(java.util.UUID processInstanceId, String variableName, java.time.Instant occurredAt) {}
