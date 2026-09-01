package com.workflowplatform.core.identityaccess.team.domain.event;

import java.time.Instant;
import java.util.UUID;

public record TeamDeletedEvent(
        UUID teamId,
        String reason,
        Instant occurredAt
) {}
