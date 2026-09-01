package com.workflowplatform.core.integration.domain.event;

import java.time.Instant;
import java.util.UUID;

public record ServiceCredentialGeneratedEvent(UUID credentialId, UUID serviceId, UUID actorId, Instant occurredAt) {
}
