package com.workflowplatform.core.jobgateway.domain.event;

import java.time.Instant;

public record BpmnErrorThrownEvent(Long jobKey, String workerId, String errorCode, Instant occurredAt) {
}
