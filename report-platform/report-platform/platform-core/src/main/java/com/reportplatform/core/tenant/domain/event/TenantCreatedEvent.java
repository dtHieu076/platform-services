package com.reportplatform.core.tenant.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record TenantCreatedEvent(
        UUID eventId,
        Instant occurredAt,
        TenantId tenantId,
        String tenantCode
) implements AuditableEvent {

    public TenantCreatedEvent {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(tenantId, "tenantId must not be null");
        Objects.requireNonNull(tenantCode, "tenantCode must not be null");
    }

    public static TenantCreatedEvent of(TenantId id, String tenantCode) {
        return new TenantCreatedEvent(UUID.randomUUID(), Instant.now(), id, tenantCode);
    }

    @Override
    public String auditAction() {
        return "TENANT_CREATED";
    }

    @Override
    public String targetType() {
        return "TENANT";
    }

    @Override
    public UUID targetId() {
        return tenantId.value();
    }

    @Override
    public String metadataJson() {
        return "{\"tenantCode\":\"" + tenantCode + "\"}";
    }
}