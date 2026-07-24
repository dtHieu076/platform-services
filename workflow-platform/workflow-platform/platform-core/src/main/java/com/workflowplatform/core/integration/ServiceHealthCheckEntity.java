package com.workflowplatform.core.integration;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "service_health_checks")
public class ServiceHealthCheckEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "service_id", nullable = false)
    private UUID serviceId;

    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt;

    @Column(name = "method", nullable = false, length = 50)
    private String method;

    @Column(name = "success", nullable = false)
    private boolean success;

    @Column(name = "latency_ms", nullable = false)
    private Integer latencyMs;

    @Column(name = "error_detail", columnDefinition = "TEXT")
    private String errorDetail;
}