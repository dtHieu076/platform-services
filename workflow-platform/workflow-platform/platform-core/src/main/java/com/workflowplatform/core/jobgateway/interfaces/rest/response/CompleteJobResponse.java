package com.workflowplatform.core.jobgateway.interfaces.rest.response;

import java.time.Instant;

public record CompleteJobResponse(Long jobKey, String status, Instant completedAt) {
}
