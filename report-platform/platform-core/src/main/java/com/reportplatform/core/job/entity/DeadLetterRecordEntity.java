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
@Table(name = "dead_letter_record")
public class DeadLetterRecordEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false, unique = true)
    private ReportJobEntity job;

    @Column(name = "failed_step", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private RetryAttemptEntity.AttemptType failedStep;

    @Column(name = "attempt_count", nullable = false)
    private Short attemptCount;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private DeadLetterStatus status;

    @Column(name = "discard_reason", columnDefinition = "TEXT")
    private String discardReason;

    @Column(name = "resolved_by_admin_id")
    private java.util.UUID resolvedByAdminId;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    public enum DeadLetterStatus {
        PENDING_REVIEW, RETRIED, DISCARDED
    }
}
