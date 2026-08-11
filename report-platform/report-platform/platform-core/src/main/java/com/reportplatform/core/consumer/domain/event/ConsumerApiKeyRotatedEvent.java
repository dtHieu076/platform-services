package com.reportplatform.core.consumer.domain.event;

import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** US-08 S2. implements AuditableEvent → audit CONSUMER_APIKEY_ROTATED.
 *  Field GIỮ NGUYÊN nên US-03 ConsumerAuthCacheEvictionListener vẫn evict đúng. */
public record ConsumerApiKeyRotatedEvent(
        UUID eventId, Instant occurredAt, ConsumerId consumerId, TenantId tenantId
) implements AuditableEvent {
    public ConsumerApiKeyRotatedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(consumerId); Objects.requireNonNull(tenantId);
    }
    public static ConsumerApiKeyRotatedEvent of(ConsumerId id, TenantId tid) {
        return new ConsumerApiKeyRotatedEvent(UUID.randomUUID(), Instant.now(), id, tid);
    }
    @Override public String auditAction() { return "CONSUMER_APIKEY_ROTATED"; }
    @Override public String targetType() { return "CONSUMER"; }
    @Override public UUID targetId() { return consumerId.value(); }
    @Override public String metadataJson() { return "{\"tenantId\":\"" + tenantId.value() + "\"}"; }
}
