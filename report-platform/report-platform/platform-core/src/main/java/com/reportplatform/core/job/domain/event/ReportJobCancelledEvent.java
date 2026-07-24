package com.reportplatform.core.job.domain.event;

import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ReportJobCancelledEvent(
        UUID eventId, Instant occurredAt,
        JobId jobId, TenantId tenantId, CorrelationId correlationId
) implements DomainEvent {
    public ReportJobCancelledEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(jobId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(correlationId);
    }
    public static ReportJobCancelledEvent of(JobId j, TenantId t, CorrelationId cid) {
        return new ReportJobCancelledEvent(UUID.randomUUID(), Instant.now(), j, t, cid);
    }
}
