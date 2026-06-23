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
@Table(name = "retry_attempt")
public class RetryAttemptEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private ReportJobEntity job;

    @Column(name = "attempt_type", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private AttemptType attemptType;

    @Column(name = "attempt_number", nullable = false)
    private Short attemptNumber;

    @Column(name = "error_code", length = 32)
    private String errorCode;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;

    @Column(name = "next_retry_at")
    private Instant nextRetryAt;

    public enum AttemptType {
        PULL, PUSH, WEBHOOK, STORAGE_UPLOAD
    }
}
