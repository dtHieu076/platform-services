package com.workflowplatform.core.integration.entity;

import com.workflowplatform.core.integration.entity.enums.HealthStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
    name = "service_health_checks",
    indexes = @Index(name = "idx_health_service_checked_at", columnList = "service_id,checked_at"))
@Getter
@Setter
@NoArgsConstructor
public class ServiceHealthCheckEntity {

  @Id private UUID id;

  @Column(name = "service_id", nullable = false)
  private UUID serviceId;

  @Column(name = "status", nullable = false, length = 50)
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

  // ============================================================
  // FACTORY
  // ============================================================

  public static ServiceHealthCheckEntity record(
      UUID serviceId,
      String status,
      String message,
      Long latencyMs,
      Map<String, Object> metadata,
      Instant now) {

    Objects.requireNonNull(serviceId, "serviceId");
    Objects.requireNonNull(now, "now");

    ServiceHealthCheckEntity entity = new ServiceHealthCheckEntity();
    entity.setId(UUID.randomUUID());
    entity.setServiceId(serviceId);
    entity.setStatus(HealthStatus.from(status).dbValue());
    entity.setMessage(message);
    entity.setLatencyMs(latencyMs);
    entity.setMetadata(metadata == null ? Map.of() : Map.copyOf(metadata));
    entity.setCheckedAt(now);
    return entity;
  }
}
