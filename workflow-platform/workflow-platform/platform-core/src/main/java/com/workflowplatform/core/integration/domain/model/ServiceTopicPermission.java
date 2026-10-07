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
    Instant revokedAt,
    UUID revokedBy) {

  public ServiceTopicPermission {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(serviceId, "serviceId");
    Objects.requireNonNull(topicId, "topicId");
    Objects.requireNonNull(topicName, "topicName");
    Objects.requireNonNull(grantedAt, "grantedAt");

    if (revokedAt == null && revokedBy != null) {
      throw new IllegalArgumentException("revokedBy must be null when revokedAt is null");
    }

    if (revokedAt != null && revokedBy == null) {
      throw new IllegalArgumentException("revokedBy is required when revokedAt is present");
    }
  }

  public static ServiceTopicPermission grant(
      UUID serviceId, UUID topicId, String topicName, UUID grantedBy, Instant now) {
    return new ServiceTopicPermission(
        UUID.randomUUID(), serviceId, topicId, TopicName.of(topicName), now, grantedBy, null, null);
  }

  public ServiceTopicPermission revoke(UUID actorId, Instant now) {
    Objects.requireNonNull(actorId, "actorId");
    Objects.requireNonNull(now, "now");

    if (!active()) {
      throw new IllegalStateException("SERVICE_TOPIC_PERMISSION_ALREADY_REVOKED");
    }

    return new ServiceTopicPermission(
        id, serviceId, topicId, topicName, grantedAt, grantedBy, now, actorId);
  }

  public boolean active() {
    return revokedAt == null;
  }
}
