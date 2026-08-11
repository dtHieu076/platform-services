package com.reportplatform.core.job.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "report_job",
        indexes = {
                @Index(name = "idx_job_tenant", columnList = "tenant_id"),
                @Index(name = "idx_job_consumer", columnList = "consumer_id"),
                @Index(name = "idx_job_definition", columnList = "definition_id"),
                @Index(name = "idx_job_status", columnList = "status"),
                @Index(name = "idx_job_correlation", columnList = "tenant_id,correlation_id"),
                @Index(name = "idx_job_submitted", columnList = "submitted_at"),
                @Index(name = "idx_job_version", columnList = "version_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class ReportJobJpaEntity extends BaseJpaEntity {
    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;
    @Column(name = "consumer_id", nullable = false)
    private UUID consumerId;
    // ---- definition snapshot ----
    @Column(name = "definition_id", nullable = false)
    private UUID definitionId;
    @Column(name = "version_id", nullable = false)
    private UUID versionId;
    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;
    @Column(name = "template_id", nullable = false)
    private UUID templateId;
    @Column(name = "template_checksum", nullable = false, length = 64)
    private String templateChecksum;
    @Column(name = "explicit_version_pin", nullable = false)
    private Boolean explicitVersionPin = false;   // US-012 S2 (Cách A)
    @Column(name = "correlation_id", nullable = false, length = 128)
    private String correlationId;
    @Column(name = "output_format", nullable = false, length = 8)
    private String outputFormat;
    @Column(name = "channel", nullable = false, length = 8)
    private String channel;
    @Column(name = "channel_reason", length = 500)
    private String channelReason;
    @Column(name = "status", nullable = false, length = 16)
    private String status;
    @Column(name = "last_failure_reason", length = 2000)
    private String lastFailureReason;
    @Column(name = "max_retry_attempts", nullable = false)
    private Integer maxRetryAttempts;
    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;
    @Column(name = "completed_at")
    private Instant completedAt;
    @OneToMany(mappedBy = "job", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("orderIndex ASC")
    private List<JobStatusHistoryJpaEntity> statusHistory = new ArrayList<>();
    @OneToMany(mappedBy = "job", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("attemptNumber ASC")
    private List<RetryAttemptJpaEntity> retryAttempts = new ArrayList<>();
}
