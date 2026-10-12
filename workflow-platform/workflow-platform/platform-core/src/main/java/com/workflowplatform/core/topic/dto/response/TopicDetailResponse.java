package com.workflowplatform.core.topic.dto.response;

import java.time.Instant;
import java.util.UUID;

public record TopicDetailResponse(
    UUID id,
    UUID environmentId,
    String name,
    String description,
    String status,
    TopicConfigResponse config,
    Instant createdAt,
    Instant updatedAt) {}
