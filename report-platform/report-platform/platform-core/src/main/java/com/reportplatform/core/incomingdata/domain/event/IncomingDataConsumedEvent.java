package com.reportplatform.core.incomingdata.domain.event;

import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record IncomingDataConsumedEvent(
        UUID eventId, Instant occurredAt,
        IncomingDataId incomingDataId, TenantId tenantId, CorrelationId correlationId
) implements DomainEvent {
    public IncomingDataConsumedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(incomingDataId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(correlationId);
    }
    public static IncomingDataConsumedEvent of(IncomingDataId id, TenantId tid, CorrelationId cid) {
        return new IncomingDataConsumedEvent(UUID.randomUUID(), Instant.now(), id, tid, cid);
    }
}
