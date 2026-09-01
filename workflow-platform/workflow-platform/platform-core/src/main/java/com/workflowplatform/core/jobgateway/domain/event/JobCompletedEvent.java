package com.workflowplatform.core.jobgateway.domain.event;

import java.time.Instant;

public record JobCompletedEvent(Long jobKey, String workerId, Instant occurredAt) {
}
