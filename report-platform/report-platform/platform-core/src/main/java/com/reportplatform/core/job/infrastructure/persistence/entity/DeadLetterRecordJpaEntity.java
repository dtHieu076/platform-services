package com.reportplatform.core.job.infrastructure.persistence.entity;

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
@Table(name = "report_job_dead_letter",
        indexes = {
                @Index(name = "idx_dlq_tenant", columnList = "tenant_id"),
                @Index(name = "idx_dlq_resolved", columnList = "resolved"),
                @Index(name = "idx_dlq_job", columnList = "job_id")
        })
@Getter
@Setter
@NoArgsConstructor
public class DeadLetterRecordJpaEntity extends BaseJpaEntity {

    @Column(name = "job_id", nullable = false)
    private UUID jobId;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "last_failure_reason", length = 2000)
    private String lastFailureReason;

    @Column(name = "total_attempts", nullable = false)
    private Integer totalAttempts;

    @Column(name = "dead_lettered_at", nullable = false)
    private Instant deadLetteredAt;

    @Column(name = "resolved", nullable = false)
    private Boolean resolved;
}
