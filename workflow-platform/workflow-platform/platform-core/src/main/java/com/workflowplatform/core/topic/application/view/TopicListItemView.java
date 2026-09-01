package com.workflowplatform.core.topic.application.view;

import java.time.Instant;
import java.util.UUID;

public record TopicListItemView(
    UUID id,
    String name,
    String description,
    String status,
    Integer maxRetryCount,
    Long retryBackoffMillis,
    Long retryTimeoutMillis,
    Instant createdAt,
    Instant updatedAt) {
}
