package com.reportplatform.core.provider.domain.event;

import com.reportplatform.core.provider.domain.model.ProviderCode;
import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * US-10 S1: phát khi đăng ký Provider. implements AuditableEvent → bridge auditlog
 * tự ghi PROVIDER_REGISTERED (actor = Admin đang đăng nhập, từ SecurityContext).
 */
public record ProviderRegisteredEvent(
        UUID eventId, Instant occurredAt,
        ProviderId providerId, TenantId tenantId, ProviderCode providerCode
) implements AuditableEvent {

    public ProviderRegisteredEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(providerId, "providerId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(providerCode, "providerCode");
    }

    public static ProviderRegisteredEvent of(ProviderId id, TenantId tid, ProviderCode c) {
        return new ProviderRegisteredEvent(UUID.randomUUID(), Instant.now(), id, tid, c);
    }

    @Override public String auditAction() { return "PROVIDER_REGISTERED"; }
    @Override public String targetType() { return "PROVIDER"; }
    @Override public UUID targetId() { return providerId.value(); }
    @Override public String metadataJson() {
        return "{\"tenantId\":\"" + tenantId.value()
                + "\",\"providerCode\":\"" + providerCode.value() + "\"}";
    }
}
