package com.reportplatform.core.job.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "report_result",
        uniqueConstraints = @UniqueConstraint(name = "uk_result_job", columnNames = "job_id"),
        indexes = @Index(name = "idx_result_expires", columnList = "expires_at"))
@Getter
@Setter
@NoArgsConstructor
public class ReportResultJpaEntity extends BaseJpaEntity {

    @Column(name = "job_id", nullable = false)
    private UUID jobId;

    @Column(name = "storage_key", nullable = false, length = 1024)
    private String storageKey;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    @Column(name = "content_type", nullable = false, length = 128)
    private String contentType;

    @Column(name = "checksum", nullable = false, length = 64)
    private String checksum;

    @Column(name = "output_format", nullable = false, length = 8)
    private String outputFormat;

    @Column(name = "rendered_at", nullable = false)
    private Instant renderedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
