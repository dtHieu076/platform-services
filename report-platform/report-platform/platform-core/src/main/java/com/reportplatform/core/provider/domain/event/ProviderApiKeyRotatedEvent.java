package com.reportplatform.core.provider.domain.event;

import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** US-11 S2. implements AuditableEvent → audit PROVIDER_APIKEY_ROTATED.
 *  Field GIỮ NGUYÊN nên US-03 ProviderAuthCacheEvictionListener vẫn evict đúng. */
public record ProviderApiKeyRotatedEvent(
        UUID eventId, Instant occurredAt, ProviderId providerId, TenantId tenantId
) implements AuditableEvent {
    public ProviderApiKeyRotatedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(providerId, "providerId");
        Objects.requireNonNull(tenantId, "tenantId");
    }
    public static ProviderApiKeyRotatedEvent of(ProviderId id, TenantId tid) {
        return new ProviderApiKeyRotatedEvent(UUID.randomUUID(), Instant.now(), id, tid);
    }
    @Override public String auditAction() { return "PROVIDER_APIKEY_ROTATED"; }
    @Override public String targetType() { return "PROVIDER"; }
    @Override public UUID targetId() { return providerId.value(); }
    @Override public String metadataJson() { return "{\"tenantId\":\"" + tenantId.value() + "\"}"; }
}
