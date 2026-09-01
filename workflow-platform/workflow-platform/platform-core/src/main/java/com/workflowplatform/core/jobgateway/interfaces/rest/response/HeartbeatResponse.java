package com.workflowplatform.core.jobgateway.interfaces.rest.response;

import java.time.Instant;

public record HeartbeatResponse(Boolean acknowledged, Integer extendedDeadlinesCount, Instant serverTimestamp, Boolean requiresReregister) {
}
