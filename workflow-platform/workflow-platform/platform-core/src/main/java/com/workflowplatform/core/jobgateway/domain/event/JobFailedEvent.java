package com.workflowplatform.core.jobgateway.domain.event;

import java.time.Instant;

public record JobFailedEvent(Long jobKey, String workerId, Instant occurredAt) {
}
