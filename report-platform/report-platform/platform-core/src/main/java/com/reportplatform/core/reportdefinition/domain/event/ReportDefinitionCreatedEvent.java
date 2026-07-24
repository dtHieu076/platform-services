package com.reportplatform.core.reportdefinition.domain.event;

import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.ReportCode;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ReportDefinitionCreatedEvent(
        UUID eventId, Instant occurredAt,
        ReportDefinitionId definitionId, TenantId tenantId, ReportCode reportCode
) implements DomainEvent {
    public ReportDefinitionCreatedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(definitionId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(reportCode);
    }
    public static ReportDefinitionCreatedEvent of(ReportDefinitionId id, TenantId tid, ReportCode c) {
        return new ReportDefinitionCreatedEvent(UUID.randomUUID(), Instant.now(), id, tid, c);
    }
}
