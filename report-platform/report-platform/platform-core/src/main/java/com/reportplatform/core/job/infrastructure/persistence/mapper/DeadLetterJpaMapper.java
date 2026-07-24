package com.reportplatform.core.job.infrastructure.persistence.mapper;

import com.reportplatform.core.job.domain.model.DeadLetterRecord;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.infrastructure.persistence.entity.DeadLetterRecordJpaEntity;
import com.reportplatform.core.shared.domain.vo.TenantId;

public final class DeadLetterJpaMapper {
    private DeadLetterJpaMapper() {}

    public static DeadLetterRecordJpaEntity toJpa(DeadLetterRecord r) {
        DeadLetterRecordJpaEntity e = new DeadLetterRecordJpaEntity();
        e.setId(r.id());
        e.setJobId(r.jobId().value());
        e.setTenantId(r.tenantId().value());
        e.setLastFailureReason(r.lastFailureReason());
        e.setTotalAttempts(r.totalAttempts());
        e.setDeadLetteredAt(r.deadLetteredAt());
        e.setResolved(r.resolved());
        return e;
    }

    public static DeadLetterRecord toDomain(DeadLetterRecordJpaEntity e) {
        return DeadLetterRecord.reconstitute(
                e.getId(),
                JobId.of(e.getJobId()),
                TenantId.of(e.getTenantId()),
                e.getLastFailureReason(),
                e.getTotalAttempts(),
                e.getDeadLetteredAt(),
                Boolean.TRUE.equals(e.getResolved())
        );
    }
}
