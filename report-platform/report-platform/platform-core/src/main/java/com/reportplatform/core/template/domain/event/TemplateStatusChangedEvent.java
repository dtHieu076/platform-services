package com.reportplatform.core.template.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateStatus;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** US-047: phát khi status template đổi. implements AuditableEvent -> auditlog tự ghi. */
public record TemplateStatusChangedEvent(
        UUID eventId, Instant occurredAt,
        TemplateId templateId, TenantId tenantId,
        TemplateStatus oldStatus, TemplateStatus newStatus
) implements AuditableEvent {
    public TemplateStatusChangedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(templateId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(oldStatus); Objects.requireNonNull(newStatus);
    }
    public static TemplateStatusChangedEvent of(TemplateId id, TenantId tid,
                                                TemplateStatus from, TemplateStatus to) {
        return new TemplateStatusChangedEvent(UUID.randomUUID(), Instant.now(), id, tid, from, to);
    }
    @Override public String auditAction() {
        return switch (newStatus) {
            case ACTIVE   -> "TEMPLATE_REACTIVATED";
            case INACTIVE -> "TEMPLATE_DEACTIVATED";
            case ARCHIVED -> "TEMPLATE_ARCHIVED";
        };
    }
    @Override public String targetType() { return "TEMPLATE"; }
    @Override public UUID targetId() { return templateId.value(); }
    @Override public String metadataJson() {
        return "{\"oldStatus\":\"" + oldStatus.name() + "\",\"newStatus\":\"" + newStatus.name() + "\"}";
    }
}
