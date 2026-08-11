package com.reportplatform.core.reportdefinition.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * US-012 S8: phát khi 1 version bị XÓA CỨNG. implements AuditableEvent -> auditlog ghi 1 dòng.
 * forced + reason ghi vào metadata để truy vết cưỡng chế. §6 R13: payload chỉ VO/primitive.
 */
public record ReportDefinitionVersionDeletedEvent(
        UUID eventId, Instant occurredAt,
        ReportDefinitionId definitionId, TenantId tenantId,
        ReportDefinitionVersionId versionId, int versionNumber,
        boolean forced, String reason
) implements AuditableEvent {
    public ReportDefinitionVersionDeletedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(definitionId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(versionId);
    }
    public static ReportDefinitionVersionDeletedEvent of(ReportDefinitionId id, TenantId tid,
                                                         ReportDefinitionVersionId vid, int versionNumber,
                                                         boolean forced, String reason) {
        return new ReportDefinitionVersionDeletedEvent(UUID.randomUUID(), Instant.now(),
                id, tid, vid, versionNumber, forced, reason);
    }
    @Override public String auditAction() { return "DEFINITION_VERSION_DELETED"; }
    @Override public String targetType() { return "REPORT_DEFINITION_VERSION"; }
    @Override public UUID targetId() { return versionId.value(); }
    @Override public String metadataJson() {
        String r = reason == null ? "null" : "\"" + jsonEscape(reason) + "\"";
        return "{\"definitionId\":\"" + definitionId.value()
                + "\",\"versionNumber\":" + versionNumber
                + ",\"forced\":" + forced
                + ",\"reason\":" + r + "}";
    }
    private static String jsonEscape(String s) {
        StringBuilder b = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> b.append(c);
            }
        }
        return b.toString();
    }
}
