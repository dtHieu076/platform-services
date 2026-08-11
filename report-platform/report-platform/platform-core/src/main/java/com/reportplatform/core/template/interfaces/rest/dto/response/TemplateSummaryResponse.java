package com.reportplatform.core.template.interfaces.rest.dto.response;

import com.reportplatform.core.template.domain.model.OutputFormat;
import com.reportplatform.core.template.domain.model.TemplateStatus;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record TemplateSummaryResponse(
        UUID id, UUID tenantId, String templateCode, String name,
        TemplateStatus status,
        Set<OutputFormat> outputFormats, Instant createdAt
) {}
