package com.workflowplatform.core.identityaccess.team.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record TeamResponse(
        UUID id,
        String name,
        String displayName,
        String description,
        boolean deleted,
        Instant createdAt,
        Instant updatedAt
) {}
