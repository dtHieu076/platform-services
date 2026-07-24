package com.reportplatform.core.provider.domain.event;

import com.reportplatform.core.provider.domain.model.ProviderCode;
import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ProviderRegisteredEvent(
        UUID eventId, Instant occurredAt,
        ProviderId providerId, TenantId tenantId, ProviderCode providerCode
) implements DomainEvent {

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
}
