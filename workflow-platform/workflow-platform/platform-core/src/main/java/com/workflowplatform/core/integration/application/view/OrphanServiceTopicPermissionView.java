package com.workflowplatform.core.integration.application.view;

import java.time.Instant;
import java.util.UUID;

public record OrphanServiceTopicPermissionView(
        UUID permissionId,
        UUID topicId,
        String topicName,
        Instant grantedAt,
        UUID grantedBy,
        Long onlineWorkerCount
) {}
