package com.reportplatform.core.template.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** US-047 S1: cập nhật metadata template -> ghi audit (không đổi version/nội dung). */
public record TemplateMetadataUpdatedEvent(
        UUID eventId, Instant occurredAt,
        TemplateId templateId, TenantId tenantId
) implements AuditableEvent {
    public TemplateMetadataUpdatedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(templateId); Objects.requireNonNull(tenantId);
    }
    public static TemplateMetadataUpdatedEvent of(TemplateId id, TenantId tid) {
        return new TemplateMetadataUpdatedEvent(UUID.randomUUID(), Instant.now(), id, tid);
    }
    @Override public String auditAction() { return "TEMPLATE_METADATA_UPDATED"; }
    @Override public String targetType() { return "TEMPLATE"; }
    @Override public UUID targetId() { return templateId.value(); }
}
