package com.reportplatform.core.consumer.domain.event;

import com.reportplatform.core.consumer.domain.model.ConsumerCode;
import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * US-07 S1: phát khi đăng ký Consumer. implements AuditableEvent → bridge auditlog
 * tự ghi CONSUMER_REGISTERED (actor = Admin đang đăng nhập, lấy từ SecurityContext).
 */
public record ConsumerRegisteredEvent(
        UUID eventId, Instant occurredAt,
        ConsumerId consumerId, TenantId tenantId, ConsumerCode consumerCode
) implements AuditableEvent {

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

    @Override public String auditAction() { return "CONSUMER_REGISTERED"; }
    @Override public String targetType() { return "CONSUMER"; }
    @Override public UUID targetId() { return consumerId.value(); }
    @Override public String metadataJson() {
        return "{\"tenantId\":\"" + tenantId.value()
                + "\",\"consumerCode\":\"" + consumerCode.value() + "\"}";
    }
}
