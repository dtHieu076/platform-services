package com.reportplatform.core.template.domain.event;

import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.JrxmlChecksum;
import com.reportplatform.core.template.domain.model.TemplateCode;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record TemplateUploadedEvent(
        UUID eventId, Instant occurredAt,
        TemplateId templateId, TenantId tenantId, TemplateCode templateCode, JrxmlChecksum checksum
) implements DomainEvent {
    public TemplateUploadedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(templateId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(templateCode); Objects.requireNonNull(checksum);
    }
    public static TemplateUploadedEvent of(TemplateId id, TenantId tid, TemplateCode c, JrxmlChecksum sum) {
        return new TemplateUploadedEvent(UUID.randomUUID(), Instant.now(), id, tid, c, sum);
    }
}
