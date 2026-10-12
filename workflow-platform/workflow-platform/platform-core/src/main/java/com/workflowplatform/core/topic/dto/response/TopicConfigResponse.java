package com.workflowplatform.core.topic.dto.response;

import java.time.Instant;
import java.util.UUID;

public record TopicConfigResponse(
    UUID id,
    UUID topicId,
    Integer maxRetryCount,
    Long retryBackoffMillis,
    Long retryTimeoutMillis,
    Instant updatedAt,
    UUID updatedBy) {}
