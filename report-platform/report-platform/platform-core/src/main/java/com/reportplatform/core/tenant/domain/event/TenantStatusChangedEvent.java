package com.reportplatform.core.tenant.domain.event;

import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.domain.model.TenantStatus;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Phát khi TenantStatus thay đổi.
 * §6 R13: payload chỉ chứa VO nguyên thủy — KHÔNG chứa Tenant aggregate.
 * Feature khác (VD job) listen event này để cancel job của tenant bị SUSPEND.
 */
public record TenantStatusChangedEvent(
        UUID eventId,
        Instant occurredAt,
        TenantId tenantId,
        TenantStatus oldStatus,
        TenantStatus newStatus,
        String reason
) implements DomainEvent {

    public TenantStatusChangedEvent {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(tenantId, "tenantId must not be null");
        Objects.requireNonNull(oldStatus, "oldStatus must not be null");
        Objects.requireNonNull(newStatus, "newStatus must not be null");
    }

    public static TenantStatusChangedEvent of(TenantId id, TenantStatus from, TenantStatus to, String reason) {
        return new TenantStatusChangedEvent(UUID.randomUUID(), Instant.now(), id, from, to, reason);
    }
}
