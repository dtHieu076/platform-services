package com.workflowplatform.core.jobgateway.interfaces.rest.response;

import java.util.UUID;

public record FailJobResponse(Long jobKey, String status, Integer retryRemaining, Boolean incidentCreated, UUID incidentId) {
}
