package com.reportplatform.core.template.application.view;

import com.reportplatform.core.template.domain.model.OutputFormat;
import com.reportplatform.core.template.domain.model.TemplateStatus;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record TemplateSummaryView(
        UUID id, UUID tenantId, String templateCode, String name,
        TemplateStatus status,
        Set<OutputFormat> outputFormats, Instant createdAt
) {}
