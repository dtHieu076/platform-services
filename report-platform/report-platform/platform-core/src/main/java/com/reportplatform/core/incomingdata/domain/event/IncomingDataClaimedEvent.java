package com.reportplatform.core.incomingdata.domain.event;

import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record IncomingDataClaimedEvent(
        UUID eventId, Instant occurredAt,
        IncomingDataId incomingDataId, TenantId tenantId, CorrelationId correlationId, UUID jobId
) implements DomainEvent {
    public IncomingDataClaimedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(incomingDataId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(correlationId); Objects.requireNonNull(jobId);
    }
    public static IncomingDataClaimedEvent of(IncomingDataId id, TenantId tid, CorrelationId cid, UUID jid) {
        return new IncomingDataClaimedEvent(UUID.randomUUID(), Instant.now(), id, tid, cid, jid);
    }
}
