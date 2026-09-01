package com.workflowplatform.core.jobgateway.domain.event;

import java.time.Instant;

public record WorkerHeartbeatReceivedEvent(String workerId, Instant occurredAt) {
}
