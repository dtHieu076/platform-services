package com.reportplatform.core.reportdefinition.application.query;

import java.util.Objects;
import java.util.UUID;

public record GetReportDefinitionQuery(UUID tenantId, UUID definitionId) {
    public GetReportDefinitionQuery {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(definitionId, "definitionId");
    }
}
