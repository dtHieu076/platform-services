package com.workflowplatform.core.integration.domain.event;

import java.time.Instant;
import java.util.UUID;

public record ServiceRegisteredEvent(UUID serviceId, UUID environmentId, String name, Instant occurredAt) {
}
