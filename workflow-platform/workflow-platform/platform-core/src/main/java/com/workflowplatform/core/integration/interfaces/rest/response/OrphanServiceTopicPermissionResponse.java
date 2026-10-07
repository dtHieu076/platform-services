package com.workflowplatform.core.integration.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record OrphanServiceTopicPermissionResponse(
        UUID permissionId,
        UUID topicId,
        String topicName,
        Instant grantedAt,
        UUID grantedBy,
        Long onlineWorkerCount
) {}
