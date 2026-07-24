package com.reportplatform.core.template.domain.event;

import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.JrxmlChecksum;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record TemplateReplacedEvent(
        UUID eventId, Instant occurredAt,
        TemplateId templateId, TenantId tenantId, JrxmlChecksum newChecksum
) implements DomainEvent {
    public TemplateReplacedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(templateId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(newChecksum);
    }
    public static TemplateReplacedEvent of(TemplateId id, TenantId tid, JrxmlChecksum sum) {
        return new TemplateReplacedEvent(UUID.randomUUID(), Instant.now(), id, tid, sum);
    }
}
