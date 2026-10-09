package com.workflowplatform.core.integration.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;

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
@AllArgsConstructor
@Builder
public class ServiceTopicPermissionJpaEntity {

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
}
