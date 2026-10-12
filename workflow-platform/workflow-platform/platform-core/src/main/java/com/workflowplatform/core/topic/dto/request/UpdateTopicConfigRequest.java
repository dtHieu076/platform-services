package com.workflowplatform.core.topic.dto.request;

public record UpdateTopicConfigRequest(
    Integer maxRetryCount, Long retryBackoffMillis, Long retryTimeoutMillis, String reason) {}
