package com.workflowplatform.core.identityaccess.team.application.view;

import java.util.UUID;

public record TeamOwnershipSummaryView(
        UUID teamId,
        long processCount,
        long serviceCount,
        long topicCount,
        boolean deletionBlocked
) {}
