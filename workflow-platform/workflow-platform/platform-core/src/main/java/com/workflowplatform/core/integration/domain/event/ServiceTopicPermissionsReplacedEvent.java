package com.workflowplatform.core.integration.domain.event;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record ServiceTopicPermissionsReplacedEvent(UUID serviceId, Set<String> topicNames, UUID actorId, Instant occurredAt) {
}
