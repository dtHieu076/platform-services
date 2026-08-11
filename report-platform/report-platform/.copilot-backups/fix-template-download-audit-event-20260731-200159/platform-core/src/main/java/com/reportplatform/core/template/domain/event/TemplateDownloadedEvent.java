package com.reportplatform.core.template.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.template.domain.model.TemplateId;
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
        UUID versionId,
        UUID tenantId,
        String fileName,
        String checksum
) implements AuditableEvent {
    public TemplateDownloadedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(templateId, "templateId");
        Objects.requireNonNull(versionId, "versionId");
        Objects.requireNonNull(tenantId, "tenantId");
    }

    public static TemplateDownloadedEvent of(
            TemplateId templateId,
            UUID versionId,
            UUID tenantId,
            String fileName,
            String checksum
    ) {
        return new TemplateDownloadedEvent(
                UUID.randomUUID(), Instant.now(), templateId, versionId, tenantId, fileName, checksum);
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
        return "{"tenantId":"" + tenantId
                + "","versionId":"" + versionId
                + "","fileName":"" + json(fileName)
                + "","checksum":"" + json(checksum) + ""}";
    }

    private static String json(String value) {
        if (value == null) return "";
        return value.replace("\", "\\").replace(""", "\"");
    }
}
