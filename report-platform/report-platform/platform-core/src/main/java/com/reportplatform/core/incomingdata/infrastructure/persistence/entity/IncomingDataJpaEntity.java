package com.reportplatform.core.incomingdata.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "incoming_data",
        indexes = {
                @Index(name = "idx_incdata_tenant_corr", columnList = "tenant_id,correlation_id"),
                @Index(name = "idx_incdata_status_expires", columnList = "status,expires_at"),
                @Index(name = "idx_incdata_provider", columnList = "provider_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class IncomingDataJpaEntity extends BaseJpaEntity {

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "provider_id", nullable = false)
    private UUID providerId;

    @Column(name = "correlation_id", nullable = false, length = 128)
    private String correlationId;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "payload_size_bytes", nullable = false)
    private Integer payloadSizeBytes;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "claimed_by_job_id")
    private UUID claimedByJobId;

    @Column(name = "claimed_at")
    private Instant claimedAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;
}
