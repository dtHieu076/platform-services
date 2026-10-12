package com.workflowplatform.core.integration.dto.response;

import java.time.Instant;
import java.util.UUID;

public record OrphanServiceTopicPermissionResponse(
    UUID permissionId,
    UUID topicId,
    String topicName,
    Instant grantedAt,
    UUID grantedBy,
    Long onlineWorkerCount) {}
