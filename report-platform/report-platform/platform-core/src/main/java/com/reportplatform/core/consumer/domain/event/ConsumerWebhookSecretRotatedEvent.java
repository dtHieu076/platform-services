package com.reportplatform.core.consumer.domain.event;

import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** US-08 S3. implements AuditableEvent → audit CONSUMER_WEBHOOK_SECRET_ROTATED. */
public record ConsumerWebhookSecretRotatedEvent(
        UUID eventId, Instant occurredAt, ConsumerId consumerId, TenantId tenantId
) implements AuditableEvent {
    public ConsumerWebhookSecretRotatedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(consumerId); Objects.requireNonNull(tenantId);
    }
    public static ConsumerWebhookSecretRotatedEvent of(ConsumerId id, TenantId tid) {
        return new ConsumerWebhookSecretRotatedEvent(UUID.randomUUID(), Instant.now(), id, tid);
    }
    @Override public String auditAction() { return "CONSUMER_WEBHOOK_SECRET_ROTATED"; }
    @Override public String targetType() { return "CONSUMER"; }
    @Override public UUID targetId() { return consumerId.value(); }
    @Override public String metadataJson() { return "{\"tenantId\":\"" + tenantId.value() + "\"}"; }
}
