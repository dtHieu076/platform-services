package com.workflowplatform.core.jobgateway.application.view;

import java.time.Instant;

public record CompleteJobView(Long jobKey, String status, Instant completedAt) {
}
