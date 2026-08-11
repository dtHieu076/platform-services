package com.reportplatform.core.reportdefinition.application.query;

import java.util.Objects;
import java.util.UUID;

public record GetVersionQuery(UUID tenantId, UUID definitionId, UUID versionId) {
    public GetVersionQuery {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(definitionId, "definitionId");
        Objects.requireNonNull(versionId, "versionId");
    }
}
