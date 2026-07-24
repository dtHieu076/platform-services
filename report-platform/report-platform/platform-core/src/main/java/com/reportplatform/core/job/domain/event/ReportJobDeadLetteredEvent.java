package com.reportplatform.core.job.domain.event;

import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ReportJobDeadLetteredEvent(
        UUID eventId, Instant occurredAt,
        JobId jobId, TenantId tenantId, String lastFailureReason, int totalAttempts
) implements DomainEvent {
    public ReportJobDeadLetteredEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(jobId); Objects.requireNonNull(tenantId);
    }
    public static ReportJobDeadLetteredEvent of(JobId j, TenantId t, String reason, int attempts) {
        return new ReportJobDeadLetteredEvent(UUID.randomUUID(), Instant.now(), j, t, reason, attempts);
    }
}
