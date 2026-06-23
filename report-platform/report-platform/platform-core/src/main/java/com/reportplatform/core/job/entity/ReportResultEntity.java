package com.reportplatform.core.job.entity;

import com.reportplatform.core.common.base.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_result")
public class ReportResultEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false, unique = true)
    private ReportJobEntity job;

    @Column(name = "storage_key", length = 512, nullable = false)
    private String storageKey;

    @Column(name = "output_format", length = 8, nullable = false)
    private String outputFormat;

    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Column(name = "checksum", length = 64)
    private String checksum;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ResultStatus status;

    @Column(name = "ttl_expires_at", nullable = false)
    private Instant ttlExpiresAt;

    public enum ResultStatus {
        AVAILABLE, EXPIRED
    }
}
