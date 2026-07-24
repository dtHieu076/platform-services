package com.reportplatform.core.reportdefinition.application.query;

import java.util.UUID;

public record ListReportDefinitionsQuery(
        UUID tenantId, String keyword, int page, int pageSize
) {
    public ListReportDefinitionsQuery {
        if (page < 0) throw new IllegalArgumentException("page >= 0");
        if (pageSize <= 0 || pageSize > 200) throw new IllegalArgumentException("pageSize 0..200");
    }
}
