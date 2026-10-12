package com.workflowplatform.core.integration.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "service_topic_permissions",
    indexes = {
      @Index(name = "idx_svc_topic_perm_service", columnList = "service_id"),
      @Index(name = "idx_svc_topic_perm_topic", columnList = "topic_id"),
      @Index(name = "idx_svc_topic_perm_active", columnList = "service_id,topic_id,revoked_at")
    })
@Getter
@Setter
@NoArgsConstructor
public class ServiceTopicPermissionEntity {

  private static final int TOPIC_NAME_MAX = 255;

  @Id private UUID id;

  @Column(name = "service_id", nullable = false)
  private UUID serviceId;

  @Column(name = "topic_id", nullable = false)
  private UUID topicId;

  @Column(name = "topic_name", nullable = false)
  private String topicName;

  @Column(name = "granted_at", nullable = false)
  private Instant grantedAt;

  @Column(name = "granted_by")
  private UUID grantedBy;

  @Column(name = "revoked_at")
  private Instant revokedAt;

  @Column(name = "revoked_by")
  private UUID revokedBy;

  // ============================================================
  // FACTORY
  // ============================================================

  public static ServiceTopicPermissionEntity grant(
      UUID serviceId, UUID topicId, String topicName, UUID grantedBy, Instant now) {

    Objects.requireNonNull(serviceId, "serviceId");
    Objects.requireNonNull(topicId, "topicId");
    Objects.requireNonNull(now, "now");

    ServiceTopicPermissionEntity entity = new ServiceTopicPermissionEntity();
    entity.setId(UUID.randomUUID());
    entity.setServiceId(serviceId);
    entity.setTopicId(topicId);
    entity.setTopicName(normalizeTopicName(topicName));
    entity.setGrantedAt(now);
    entity.setGrantedBy(grantedBy);
    entity.setRevokedAt(null);
    entity.setRevokedBy(null);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  public void revoke(UUID actorId, Instant now) {
    Objects.requireNonNull(actorId, "actorId");
    Objects.requireNonNull(now, "now");

    if (!active()) {
      throw BusinessException.of(
          ErrorCode.SERVICE_TOPIC_PERMISSION_NOT_FOUND, "Topic permission is already revoked");
    }

    this.revokedAt = now;
    this.revokedBy = actorId;
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public boolean active() {
    return revokedAt == null;
  }

  // ============================================================
  // VALIDATION HELPERS
  // ============================================================

  private static String normalizeTopicName(String value) {
    if (value == null) {
      throw new IllegalArgumentException("topicName is required");
    }
    String normalized = value.trim();
    if (normalized.isBlank() || normalized.length() > TOPIC_NAME_MAX) {
      throw new IllegalArgumentException("invalid topicName");
    }
    return normalized;
  }
}
