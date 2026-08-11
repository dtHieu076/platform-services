package com.reportplatform.core.consumer.domain.event;

import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** US-08 S1: phát khi cập nhật profile Consumer → audit CONSUMER_UPDATED. */
public record ConsumerProfileUpdatedEvent(
        UUID eventId, Instant occurredAt, ConsumerId consumerId, TenantId tenantId
) implements AuditableEvent {
    public ConsumerProfileUpdatedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(consumerId); Objects.requireNonNull(tenantId);
    }
    public static ConsumerProfileUpdatedEvent of(ConsumerId id, TenantId tid) {
        return new ConsumerProfileUpdatedEvent(UUID.randomUUID(), Instant.now(), id, tid);
    }
    @Override public String auditAction() { return "CONSUMER_UPDATED"; }
    @Override public String targetType() { return "CONSUMER"; }
    @Override public UUID targetId() { return consumerId.value(); }
    @Override public String metadataJson() { return "{\"tenantId\":\"" + tenantId.value() + "\"}"; }
}
