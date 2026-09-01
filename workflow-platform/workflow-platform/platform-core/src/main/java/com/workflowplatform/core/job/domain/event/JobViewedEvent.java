package com.workflowplatform.core.job.domain.event;

import java.time.Instant;
import java.util.UUID;

public record JobViewedEvent(UUID jobId, UUID viewerId, Instant occurredAt) {
}
