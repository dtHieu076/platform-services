package com.reportplatform.core.provider.domain.event;

import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** US-11 S1: phát khi cập nhật profile/retry policy Provider → audit PROVIDER_UPDATED. */
public record ProviderProfileUpdatedEvent(
        UUID eventId, Instant occurredAt, ProviderId providerId, TenantId tenantId
) implements AuditableEvent {
    public ProviderProfileUpdatedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(providerId, "providerId");
        Objects.requireNonNull(tenantId, "tenantId");
    }
    public static ProviderProfileUpdatedEvent of(ProviderId id, TenantId tid) {
        return new ProviderProfileUpdatedEvent(UUID.randomUUID(), Instant.now(), id, tid);
    }
    @Override public String auditAction() { return "PROVIDER_UPDATED"; }
    @Override public String targetType() { return "PROVIDER"; }
    @Override public UUID targetId() { return providerId.value(); }
    @Override public String metadataJson() { return "{\"tenantId\":\"" + tenantId.value() + "\"}"; }
}
