package com.workflowplatform.core.jobgateway.application.view;

import java.time.Instant;

public record HeartbeatView(Boolean acknowledged, Integer extendedDeadlinesCount, Instant serverTimestamp, Boolean requiresReregister) {
}
