package com.workflowplatform.core.topic.domain.event;

import java.time.Instant;
import java.util.UUID;

public record TopicConfigUpdatedEvent(UUID topicId, UUID actorId, Instant occurredAt) {
}
