package com.workflowplatform.core.processinstance.domain.event;

public record ProcessInstanceSyncedEvent(java.util.UUID processInstanceId, String sourceRecordType, java.time.Instant occurredAt) {}
