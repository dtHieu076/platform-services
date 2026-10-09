package com.workflowplatform.core.integration.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
    name = "service_health_checks",
    indexes = {
      @Index(name = "idx_health_service_checked_at", columnList = "service_id,checked_at")
    })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceHealthCheckJpaEntity {

  @Id private UUID id;

  @Column(name = "service_id", nullable = false)
  private UUID serviceId;

  @Column(name = "status", nullable = false)
  private String status;

  @Column(name = "message", columnDefinition = "TEXT")
  private String message;

  @Column(name = "latency_ms")
  private Long latencyMs;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "metadata", columnDefinition = "jsonb")
  private Map<String, Object> metadata;

  @Column(name = "checked_at", nullable = false)
  private Instant checkedAt;
}
