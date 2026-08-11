package com.reportplatform.core.template.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.TemplateComplexity;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateVersionId;
import com.reportplatform.core.template.domain.model.TemplateVersionNumber;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Phát khi 1 TemplateVersion được publish (US-009 S1). implements AuditableEvent
 * -> listener chung ở auditlog tự ghi 1 dòng audit (mirror TenantStatusChangedEvent).
 * §6 R13: payload chỉ VO/primitive.
 */
public record TemplateVersionPublishedEvent(
        UUID eventId,
        Instant occurredAt,
        TemplateId templateId,
        TenantId tenantId,
        TemplateVersionId versionId,
        TemplateVersionNumber versionNumber,
        TemplateComplexity complexity,
        int subReportCount
) implements AuditableEvent {
    public TemplateVersionPublishedEvent {
        Objects.requireNonNull(eventId);
        Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(templateId);
        Objects.requireNonNull(tenantId);
        Objects.requireNonNull(versionId);
        Objects.requireNonNull(versionNumber);
        Objects.requireNonNull(complexity);
    }

    public static TemplateVersionPublishedEvent of(TemplateId templateId, TenantId tenantId,
                                                   TemplateVersionId versionId,
                                                   TemplateVersionNumber versionNumber,
                                                   TemplateComplexity complexity, int subReportCount) {
        return new TemplateVersionPublishedEvent(UUID.randomUUID(), Instant.now(),
                templateId, tenantId, versionId, versionNumber, complexity, subReportCount);
    }

    // ---- AuditableEvent ----------------------------------------------------
    @Override public String auditAction() { return "TEMPLATE_VERSION_PUBLISHED"; }
    @Override public String targetType() { return "TEMPLATE_VERSION"; }
    @Override public UUID targetId() { return versionId.value(); }
    @Override public String metadataJson() {
        return "{\"templateId\":\"" + templateId.value()
                + "\",\"versionNumber\":" + versionNumber.value()
                + ",\"complexity\":\"" + complexity.name()
                + "\",\"subReportCount\":" + subReportCount + "}";
    }
}
