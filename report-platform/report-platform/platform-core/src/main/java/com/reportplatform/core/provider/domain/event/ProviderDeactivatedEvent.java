package com.reportplatform.core.provider.domain.event;

import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ProviderDeactivatedEvent(
        UUID eventId, Instant occurredAt,
        ProviderId providerId, TenantId tenantId
) implements DomainEvent {

    public ProviderDeactivatedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(providerId, "providerId");
        Objects.requireNonNull(tenantId, "tenantId");
    }

    public static ProviderDeactivatedEvent of(ProviderId id, TenantId tid) {
        return new ProviderDeactivatedEvent(UUID.randomUUID(), Instant.now(), id, tid);
    }
}
