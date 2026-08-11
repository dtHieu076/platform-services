package com.reportplatform.core.reportdefinition.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** US-012 S3: phát khi 1 field bị đánh dấu deprecated. implements AuditableEvent -> auditlog ghi. */
public record ReportDefinitionFieldDeprecatedEvent(
        UUID eventId, Instant occurredAt,
        ReportDefinitionId definitionId, TenantId tenantId,
        ReportDefinitionVersionId versionId, String fieldName, int deprecatedSinceVersion
) implements AuditableEvent {
    public ReportDefinitionFieldDeprecatedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(definitionId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(versionId); Objects.requireNonNull(fieldName);
    }
    public static ReportDefinitionFieldDeprecatedEvent of(ReportDefinitionId id, TenantId tid,
                                                          ReportDefinitionVersionId vid,
                                                          String field, int since) {
        return new ReportDefinitionFieldDeprecatedEvent(UUID.randomUUID(), Instant.now(),
                id, tid, vid, field, since);
    }
    @Override public String auditAction() { return "DEFINITION_FIELD_DEPRECATED"; }
    @Override public String targetType() { return "REPORT_DEFINITION"; }
    @Override public UUID targetId() { return definitionId.value(); }
    @Override public String metadataJson() {
        return "{\"versionId\":\"" + versionId.value() + "\",\"field\":\"" + fieldName
                + "\",\"deprecatedSinceVersion\":" + deprecatedSinceVersion + "}";
    }
}
