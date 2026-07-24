package com.reportplatform.core.consumer.domain.event;

import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ConsumerDeactivatedEvent(
        UUID eventId, Instant occurredAt, ConsumerId consumerId, TenantId tenantId
) implements DomainEvent {
    public ConsumerDeactivatedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(consumerId); Objects.requireNonNull(tenantId);
    }
    public static ConsumerDeactivatedEvent of(ConsumerId id, TenantId tid) {
        return new ConsumerDeactivatedEvent(UUID.randomUUID(), Instant.now(), id, tid);
    }
}
