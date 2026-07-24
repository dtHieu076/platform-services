package com.reportplatform.core.template.application.query;

import com.reportplatform.core.template.domain.model.OutputFormat;

import java.util.UUID;

public record ListTemplatesQuery(
        UUID tenantId, String keyword, OutputFormat outputFormat, int page, int pageSize
) {
    public ListTemplatesQuery {
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (pageSize <= 0 || pageSize > 200) throw new IllegalArgumentException("pageSize 0..200");
    }
}
