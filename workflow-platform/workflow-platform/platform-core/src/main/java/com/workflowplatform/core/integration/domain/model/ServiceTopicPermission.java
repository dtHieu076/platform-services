package com.workflowplatform.core.integration.domain.model;

import com.workflowplatform.core.integration.domain.valueobject.TopicName;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ServiceTopicPermission(
        UUID id,
        UUID serviceId,
        UUID topicId,
        TopicName topicName,
        Instant grantedAt,
        UUID grantedBy,
        Instant revokedAt
) {

    public ServiceTopicPermission {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(serviceId, "serviceId");
        Objects.requireNonNull(topicId, "topicId");
        Objects.requireNonNull(topicName, "topicName");
        Objects.requireNonNull(grantedAt, "grantedAt");
    }

    public static ServiceTopicPermission grant(
            UUID serviceId,
            UUID topicId,
            String topicName,
            UUID grantedBy,
            Instant now
    ) {
        return new ServiceTopicPermission(
                UUID.randomUUID(),
                serviceId,
                topicId,
                TopicName.of(topicName),
                now,
                grantedBy,
                null
        );
    }

    public boolean active() {
        return revokedAt == null;
    }
}