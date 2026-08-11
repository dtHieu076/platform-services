package com.reportplatform.core.template.application.query;

import java.util.Objects;
import java.util.UUID;

public record DownloadTemplateQuery(UUID tenantId, UUID templateId, UUID versionId) {
    public DownloadTemplateQuery {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(templateId, "templateId");
        Objects.requireNonNull(versionId, "versionId");
    }
}
