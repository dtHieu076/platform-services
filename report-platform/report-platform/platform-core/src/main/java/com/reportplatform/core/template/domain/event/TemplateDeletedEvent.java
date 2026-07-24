package com.reportplatform.core.template.domain.event;

import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.StorageObjectKey;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record TemplateDeletedEvent(
        UUID eventId, Instant occurredAt,
        TemplateId templateId, TenantId tenantId, StorageObjectKey storageKey
) implements DomainEvent {
    public TemplateDeletedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(templateId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(storageKey);
    }
    public static TemplateDeletedEvent of(TemplateId id, TenantId tid, StorageObjectKey key) {
        return new TemplateDeletedEvent(UUID.randomUUID(), Instant.now(), id, tid, key);
    }
}
