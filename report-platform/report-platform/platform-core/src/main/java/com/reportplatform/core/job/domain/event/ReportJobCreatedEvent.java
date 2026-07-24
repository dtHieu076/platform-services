package com.reportplatform.core.job.domain.event;

import com.reportplatform.core.job.domain.model.JobChannel;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ReportJobCreatedEvent(
        UUID eventId, Instant occurredAt,
        JobId jobId, TenantId tenantId, UUID consumerId, CorrelationId correlationId,
        JobChannel channel, UUID definitionId
) implements DomainEvent {
    public ReportJobCreatedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(jobId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(consumerId); Objects.requireNonNull(correlationId);
        Objects.requireNonNull(channel); Objects.requireNonNull(definitionId);
    }
    public static ReportJobCreatedEvent of(JobId j, TenantId t, UUID c, CorrelationId cid,
                                           JobChannel ch, UUID defId) {
        return new ReportJobCreatedEvent(UUID.randomUUID(), Instant.now(), j, t, c, cid, ch, defId);
    }
}
