package com.reportplatform.core.reportdefinition.domain.event;

import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;
import com.reportplatform.core.reportdefinition.domain.model.VersionNumber;
import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ReportDefinitionVersionPublishedEvent(
        UUID eventId, Instant occurredAt,
        ReportDefinitionId definitionId, TenantId tenantId,
        ReportDefinitionVersionId versionId, VersionNumber versionNumber
) implements DomainEvent {
    public ReportDefinitionVersionPublishedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(definitionId); Objects.requireNonNull(tenantId);
        Objects.requireNonNull(versionId); Objects.requireNonNull(versionNumber);
    }
    public static ReportDefinitionVersionPublishedEvent of(ReportDefinitionId d, TenantId t,
                                                           ReportDefinitionVersionId v, VersionNumber n) {
        return new ReportDefinitionVersionPublishedEvent(UUID.randomUUID(), Instant.now(), d, t, v, n);
    }
}
