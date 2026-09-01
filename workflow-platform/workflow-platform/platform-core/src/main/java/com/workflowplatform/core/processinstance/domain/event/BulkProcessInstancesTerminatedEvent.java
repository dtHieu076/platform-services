package com.workflowplatform.core.processinstance.domain.event;

public record BulkProcessInstancesTerminatedEvent(
    int affectedCount, java.time.Instant occurredAt
) {}
