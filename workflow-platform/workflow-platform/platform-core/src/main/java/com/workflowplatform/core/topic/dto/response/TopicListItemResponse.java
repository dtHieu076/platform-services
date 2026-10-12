package com.workflowplatform.core.topic.dto.response;

import java.time.Instant;
import java.util.UUID;

public record TopicListItemResponse(
    UUID id,
    String name,
    String description,
    String status,
    Integer maxRetryCount,
    Long retryBackoffMillis,
    Long retryTimeoutMillis,
    Instant createdAt,
    Instant updatedAt) {}
