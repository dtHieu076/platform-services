package com.reportplatform.core.template.domain.event;
import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateVersionId;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
public record TemplateDownloadedEvent(
        UUID eventId, Instant occurredAt, TemplateId templateId,
        TenantId tenantId, TemplateVersionId versionId
) implements AuditableEvent {
    public TemplateDownloadedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(templateId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(versionId);
    }
    public static TemplateDownloadedEvent of(TemplateId templateId, TenantId tenantId,
                                             TemplateVersionId versionId) {
        return new TemplateDownloadedEvent(UUID.randomUUID(), Instant.now(),
                templateId, tenantId, versionId);
    }
    @Override public String auditAction() { return "TEMPLATE_VERSION_DOWNLOADED"; }
    @Override public String targetType() { return "TEMPLATE_VERSION"; }
    @Override public UUID targetId() { return versionId.value(); }
    @Override public String metadataJson() {
        return "{\"templateId\":\"" + templateId.value()
                + "\",\"versionId\":\"" + versionId.value() + "\"}";
    }
}
