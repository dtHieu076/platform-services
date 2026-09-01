package com.workflowplatform.core.integration.application.view;

import java.time.Instant;
import java.util.UUID;

public record ServiceTopicPermissionView(
        UUID id,
        UUID serviceId,
        UUID topicId,
        String topicName,
        Instant grantedAt,
        UUID grantedBy,
        Instant revokedAt
) {}