package com.reportplatform.core.template.application.view;

import com.reportplatform.core.template.domain.model.OutputFormat;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record TemplateView(
        UUID id, UUID tenantId, String templateCode, String name, String description,
        Set<OutputFormat> outputFormats,
        String checksum,
        String storageKey,
        List<TemplateParameterView> parameters,
        Instant createdAt, Instant updatedAt
) {}
