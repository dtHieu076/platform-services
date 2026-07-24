package com.reportplatform.core.job.domain.event;

import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ReportJobFailedEvent(
        UUID eventId, Instant occurredAt,
        JobId jobId, TenantId tenantId, UUID consumerId, CorrelationId correlationId,
        String failureReason, int attemptsUsed, boolean retryable
) implements DomainEvent {
    public ReportJobFailedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(jobId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(consumerId); Objects.requireNonNull(correlationId);
    }
    public static ReportJobFailedEvent of(JobId j, TenantId t, UUID c, CorrelationId cid,
                                          String reason, int attemptsUsed, boolean retryable) {
        return new ReportJobFailedEvent(UUID.randomUUID(), Instant.now(), j, t, c, cid,
                reason, attemptsUsed, retryable);
    }
}
