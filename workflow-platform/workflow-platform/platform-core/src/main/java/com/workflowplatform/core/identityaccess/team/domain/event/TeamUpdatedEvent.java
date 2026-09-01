package com.workflowplatform.core.identityaccess.team.domain.event;

import java.time.Instant;
import java.util.UUID;

public record TeamUpdatedEvent(
        UUID teamId,
        String displayName,
        Instant occurredAt
) {}
