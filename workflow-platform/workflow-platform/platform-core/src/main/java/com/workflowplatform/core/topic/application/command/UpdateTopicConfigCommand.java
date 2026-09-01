package com.workflowplatform.core.topic.application.command;

import java.util.UUID;

public record UpdateTopicConfigCommand(
    String environment,
    UUID topicId,
    Integer maxRetryCount,
    Long retryBackoffMillis,
    Long retryTimeoutMillis,
    String reason) {
}
