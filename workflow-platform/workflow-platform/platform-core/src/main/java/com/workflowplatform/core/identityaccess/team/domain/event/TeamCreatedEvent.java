package com.workflowplatform.core.identityaccess.team.domain.event;

import java.time.Instant;
import java.util.UUID;

public record TeamCreatedEvent(
        UUID teamId,
        String name,
        String displayName,
        Instant occurredAt
) {}
