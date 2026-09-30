package com.workflowplatform.core.identityaccess.team.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record TeamListItemResponse(
        UUID id,
        String name,
        String displayName,
        String description,
        String status,
        Instant createdAt,
        Instant updatedAt,
        Instant deletedAt
) {
}