package com.workflowplatform.core.identityaccess.team.application.view;

import java.time.Instant;
import java.util.UUID;

public record TeamListItemView(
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