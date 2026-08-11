package com.reportplatform.core.template.application.query;
import com.reportplatform.core.template.domain.model.OutputFormat;
import com.reportplatform.core.template.domain.model.TemplateStatus;
import java.util.Objects;
import java.util.UUID;
public record ListTemplatesQuery(
        UUID tenantId, String keyword,
        String templateCode, TemplateStatus status,
        OutputFormat outputFormat, int page, int pageSize
) {
    public ListTemplatesQuery {
        Objects.requireNonNull(tenantId, "tenantId");
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (pageSize <= 0 || pageSize > 200) throw new IllegalArgumentException("pageSize 1..200");
    }
}
