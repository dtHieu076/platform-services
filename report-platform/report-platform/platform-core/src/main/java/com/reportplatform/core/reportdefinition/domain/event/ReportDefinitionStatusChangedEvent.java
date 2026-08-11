package com.reportplatform.core.reportdefinition.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.reportdefinition.domain.model.DefinitionStatus;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * US-011 S5: phát khi DefinitionStatus đổi (ACTIVE↔INACTIVE). implements AuditableEvent
 * -> listener chung ở auditlog tự ghi 1 dòng (mirror TenantStatusChangedEvent).
 * §6 R13: payload chỉ VO/primitive.
 */
public record ReportDefinitionStatusChangedEvent(
        UUID eventId, Instant occurredAt,
        ReportDefinitionId definitionId, TenantId tenantId,
        DefinitionStatus oldStatus, DefinitionStatus newStatus
) implements AuditableEvent {
    public ReportDefinitionStatusChangedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(definitionId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(oldStatus); Objects.requireNonNull(newStatus);
    }
    public static ReportDefinitionStatusChangedEvent of(ReportDefinitionId id, TenantId tid,
                                                        DefinitionStatus from, DefinitionStatus to) {
        return new ReportDefinitionStatusChangedEvent(UUID.randomUUID(), Instant.now(), id, tid, from, to);
    }
    @Override public String auditAction() {
        return newStatus == DefinitionStatus.ACTIVE ? "DEFINITION_ACTIVATED" : "DEFINITION_DEACTIVATED";
    }
    @Override public String targetType() { return "REPORT_DEFINITION"; }
    @Override public UUID targetId() { return definitionId.value(); }
    @Override public String metadataJson() {
        return "{\"oldStatus\":\"" + oldStatus.name() + "\",\"newStatus\":\"" + newStatus.name() + "\"}";
    }
}
