package com.reportplatform.core.template.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.template.domain.model.OutputFormat;
import com.reportplatform.core.template.domain.model.TemplateStatus;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TemplateResponse(
        UUID id, UUID tenantId, String templateCode, String name, String description,
        TemplateStatus status,
        Set<OutputFormat> outputFormats,
        List<TemplateVersionResponse> versions,
        Instant createdAt, Instant updatedAt
) {}
