package com.workflowplatform.core.topic.interfaces.rest.request;

public record UpdateTopicConfigRequest(Integer maxRetryCount, Long retryBackoffMillis, Long retryTimeoutMillis, String reason) {
}
