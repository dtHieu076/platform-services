package com.workflowplatform.core.jobgateway.application.view;

import java.util.UUID;

public record FailJobView(Long jobKey, String status, Integer retryRemaining, Boolean incidentCreated, UUID incidentId) {
}
