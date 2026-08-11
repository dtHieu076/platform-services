package com.reportplatform.core.template.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateVersionId;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * US-040 S4: audit event emitted when an Admin downloads the original .jrxml file.
 */
public record TemplateDownloadedEvent(
        UUID eventId,
        Instant occurredAt,
        TemplateId templateId,
        TenantId tenantId,
        TemplateVersionId versionId,
        String templateCode,
        String checksum
) implements AuditableEvent {
    public TemplateDownloadedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(templateId, "templateId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(versionId, "versionId");
    }

    public static TemplateDownloadedEvent of(
            TemplateId templateId,
            TenantId tenantId,
            TemplateVersionId versionId,
            String templateCode,
            String checksum
    ) {
        return new TemplateDownloadedEvent(
                UUID.randomUUID(),
                Instant.now(),
                templateId,
                tenantId,
                versionId,
                templateCode,
                checksum
        );
    }

    @Override
    public String auditAction() {
        return "TEMPLATE_DOWNLOADED";
    }

    @Override
    public String targetType() {
        return "REPORT_TEMPLATE";
    }

    @Override
    public UUID targetId() {
        return templateId.value();
    }

    @Override
    public String metadataJson() {
        return "{\"tenantId\":\"" + tenantId.value()
                + "\",\"versionId\":\"" + versionId.value()
                + "\",\"templateCode\":\"" + escape(templateCode)
                + "\",\"checksum\":\"" + escape(checksum)
                + "\"}";
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
