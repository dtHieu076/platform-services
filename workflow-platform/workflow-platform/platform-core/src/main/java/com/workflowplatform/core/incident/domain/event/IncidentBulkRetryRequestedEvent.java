package com.workflowplatform.core.incident.domain.event;

import java.time.Instant;
import java.util.UUID;

public record IncidentBulkRetryRequestedEvent(
    int matchedCount, UUID backgroundJobId, Instant occurredAt) {}
