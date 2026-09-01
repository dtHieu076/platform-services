package com.workflowplatform.core.jobgateway.interfaces.rest.request;

public record FailJobRequest(String workerId, String errorMessage, String errorDetails, Long retryBackoffMs) {
}
