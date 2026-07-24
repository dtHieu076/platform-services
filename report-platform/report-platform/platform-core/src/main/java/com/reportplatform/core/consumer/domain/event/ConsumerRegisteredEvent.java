package com.reportplatform.core.consumer.domain.event;

import com.reportplatform.core.consumer.domain.model.ConsumerCode;
import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ConsumerRegisteredEvent(
        UUID eventId, Instant occurredAt,
        ConsumerId consumerId, TenantId tenantId, ConsumerCode consumerCode
) implements DomainEvent {

    public ConsumerRegisteredEvent {
        Objects.requireNonNull(eventId);
        Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(consumerId);
        Objects.requireNonNull(tenantId);
        Objects.requireNonNull(consumerCode);
    }

    public static ConsumerRegisteredEvent of(ConsumerId id, TenantId tid, ConsumerCode c) {
        return new ConsumerRegisteredEvent(UUID.randomUUID(), Instant.now(), id, tid, c);
    }
}
