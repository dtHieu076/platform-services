package com.workflowplatform.core.jobgateway.domain.event;

import java.time.Instant;
import java.util.UUID;

public record WorkerRegisteredEvent(String workerId, UUID serviceId, Instant occurredAt) {
}
