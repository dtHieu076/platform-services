package com.reportplatform.core.job.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "report_job_retry_attempt",
        indexes = @Index(name = "idx_job_retry_job", columnList = "job_id"))
@Getter
@Setter
@NoArgsConstructor
public class RetryAttemptJpaEntity extends BaseJpaEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private ReportJobJpaEntity job;

    @Column(name = "attempt_number", nullable = false)
    private Integer attemptNumber;

    @Column(name = "failure_reason", length = 2000)
    private String failureReason;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;
}
