package com.workflowplatform.core.integration.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter @Setter
@Entity
@Table(name = "service_health_checks")
public class ServiceHealthCheckJpaEntity {
    @Id private UUID id;
    @Column(name = "service_id", nullable = false) private UUID serviceId;
    @Column(name = "status", nullable = false) private String status;
    @Column(name = "message", columnDefinition = "TEXT") private String message;
    @Column(name = "latency_ms") private Long latencyMs;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "metadata", columnDefinition = "jsonb") private Map<String, Object> metadata;
    @Column(name = "checked_at", nullable = false) private Instant checkedAt;
}
