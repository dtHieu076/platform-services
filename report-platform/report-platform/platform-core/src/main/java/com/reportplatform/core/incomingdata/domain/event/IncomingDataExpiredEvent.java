package com.reportplatform.core.incomingdata.domain.event;

import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record IncomingDataExpiredEvent(
        UUID eventId, Instant occurredAt,
        IncomingDataId incomingDataId, TenantId tenantId, CorrelationId correlationId
) implements DomainEvent {
    public IncomingDataExpiredEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(incomingDataId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(correlationId);
    }
    public static IncomingDataExpiredEvent of(IncomingDataId id, TenantId tid, CorrelationId cid) {
        return new IncomingDataExpiredEvent(UUID.randomUUID(), Instant.now(), id, tid, cid);
    }
}
