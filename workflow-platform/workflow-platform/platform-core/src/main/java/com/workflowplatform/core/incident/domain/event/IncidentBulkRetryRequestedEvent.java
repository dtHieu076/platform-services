package com.workflowplatform.core.incident.domain.event;

public record IncidentBulkRetryRequestedEvent(int matchedCount, java.util.UUID backgroundJobId, java.time.Instant occurredAt) {}
