package com.workflowplatform.core.identityaccess.team.application.view;

import java.time.Instant;
import java.util.UUID;

public record TeamDetailView(
        UUID id,
        String name,
        String displayName,
        String description,
        TeamOwnershipSummaryView ownership,
        boolean deleted,
        Instant createdAt,
        Instant updatedAt
) {}
