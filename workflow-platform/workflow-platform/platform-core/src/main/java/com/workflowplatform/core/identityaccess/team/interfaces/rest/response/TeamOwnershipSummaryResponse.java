package com.workflowplatform.core.identityaccess.team.interfaces.rest.response;

import java.util.UUID;

public record TeamOwnershipSummaryResponse(
        UUID teamId,
        long processCount,
        long serviceCount,
        long topicCount,
        boolean deletionBlocked
) {}
