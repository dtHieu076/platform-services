package com.workflowplatform.core.identityaccess.team.application.view;

import java.time.Instant;
import java.util.UUID;

public record TeamView(
        UUID id,
        String name,
        String displayName,
        String description,
        boolean deleted,
        Instant createdAt,
        Instant updatedAt
) {}
