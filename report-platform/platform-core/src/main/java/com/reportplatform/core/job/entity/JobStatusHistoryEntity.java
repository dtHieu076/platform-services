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
@Table(name = "job_status_history")
public class JobStatusHistoryEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private ReportJobEntity job;

    @Column(name = "from_status", length = 20)
    @Enumerated(EnumType.STRING)
    private ReportJobEntity.JobStatus fromStatus;

    @Column(name = "to_status", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private ReportJobEntity.JobStatus toStatus;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "actor_type", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ActorType actorType;

    public enum ActorType {
        SYSTEM, CONSUMER, ADMIN
    }
}
