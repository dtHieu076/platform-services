package com.reportplatform.core.reportdefinition.application.query;

import com.reportplatform.core.reportdefinition.domain.model.DefinitionStatus;
import java.util.Objects;
import java.util.UUID;

public record ListReportDefinitionsQuery(
        UUID tenantId, String keyword,
        String reportCode, DefinitionStatus status, int page, int pageSize
) {
    public ListReportDefinitionsQuery {
        Objects.requireNonNull(tenantId, "tenantId");
        if (page < 0) throw new IllegalArgumentException("page >= 0");
        if (pageSize <= 0 || pageSize > 200) throw new IllegalArgumentException("pageSize 1..200");
    }
}
