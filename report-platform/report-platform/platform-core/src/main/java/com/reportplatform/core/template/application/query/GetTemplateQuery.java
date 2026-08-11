package com.reportplatform.core.template.application.query;

import java.util.Objects;
import java.util.UUID;

public record GetTemplateQuery(UUID tenantId, UUID templateId) {
    public GetTemplateQuery {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(templateId, "templateId");
    }
}
