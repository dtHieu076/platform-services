package com.workflowplatform.core.integration.domain.event;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record ServiceProcessPermissionsReplacedEvent(UUID serviceId, Set<UUID> processDefinitionIds, UUID actorId, Instant occurredAt) {
}
