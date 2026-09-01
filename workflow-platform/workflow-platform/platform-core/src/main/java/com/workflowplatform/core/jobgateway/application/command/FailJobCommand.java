package com.workflowplatform.core.jobgateway.application.command;

public record FailJobCommand(
        String apiKey,
        String environment,
        Long jobKey,
        String workerId,
        String errorMessage,
        String errorDetails,
        Long retryBackoffMs) {
}
