package com.reportplatform.core.incomingdata.domain.event;

import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record IncomingDataReceivedEvent(
        UUID eventId, Instant occurredAt,
        IncomingDataId incomingDataId, TenantId tenantId, UUID providerId, CorrelationId correlationId
) implements DomainEvent {
    public IncomingDataReceivedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(incomingDataId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(providerId); Objects.requireNonNull(correlationId);
    }
    public static IncomingDataReceivedEvent of(IncomingDataId id, TenantId tid, UUID pid, CorrelationId cid) {
        return new IncomingDataReceivedEvent(UUID.randomUUID(), Instant.now(), id, tid, pid, cid);
    }
}
