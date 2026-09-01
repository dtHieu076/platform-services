package com.workflowplatform.core.identityaccess.team.interfaces.rest.response;

import com.workflowplatform.core.identityaccess.team.application.view.TeamOwnershipSummaryView;
import java.time.Instant;
import java.util.UUID;

public record TeamDetailResponse(
        UUID id,
        String name,
        String displayName,
        String description,
        TeamOwnershipSummaryView ownership,
        boolean deleted,
        Instant createdAt,
        Instant updatedAt
) {}
