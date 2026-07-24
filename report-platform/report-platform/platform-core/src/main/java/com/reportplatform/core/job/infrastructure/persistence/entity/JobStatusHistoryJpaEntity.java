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
@Table(name = "report_job_status_history",
        indexes = @Index(name = "idx_job_history_job", columnList = "job_id"))
@Getter
@Setter
@NoArgsConstructor
public class JobStatusHistoryJpaEntity extends BaseJpaEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private ReportJobJpaEntity job;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(name = "from_status", length = 16)
    private String fromStatus;

    @Column(name = "to_status", nullable = false, length = 16)
    private String toStatus;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;
}
