package com.reportplatform.core.template.application.view;

import com.reportplatform.core.template.domain.model.OutputFormat;
import com.reportplatform.core.template.domain.model.TemplateStatus;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record TemplateView(
        UUID id, UUID tenantId, String templateCode, String name, String description,
        TemplateStatus status,
        Set<OutputFormat> outputFormats,
        List<TemplateVersionView> versions,
        Instant createdAt, Instant updatedAt
) {}
