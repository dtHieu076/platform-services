package com.workflowplatform.core.topic.application.view;

import java.time.Instant;
import java.util.UUID;

public record TopicDetailView(
    UUID id,
    UUID environmentId,
    String name,
    String description,
    String status,
    TopicConfigView config,
    Instant createdAt,
    Instant updatedAt) {
}
