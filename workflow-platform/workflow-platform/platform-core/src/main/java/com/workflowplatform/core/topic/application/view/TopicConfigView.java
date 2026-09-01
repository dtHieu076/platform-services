package com.workflowplatform.core.topic.application.view;

import java.time.Instant;
import java.util.UUID;

public record TopicConfigView(
    UUID id,
    UUID topicId,
    Integer maxRetryCount,
    Long retryBackoffMillis,
    Long retryTimeoutMillis,
    Instant updatedAt,
    UUID updatedBy) {
}
