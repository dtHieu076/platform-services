package com.reportplatform.core.template.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.template.domain.model.TemplateComplexity;
import com.reportplatform.core.template.domain.model.TemplateVersionStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TemplateVersionResponse(
        UUID versionId,
        int versionNumber,
        TemplateVersionStatus status,
        String checksum,
        String storageKey,
        TemplateComplexity complexity,
        int subReportCount,
        List<TemplateParameterResponse> parameters,
        Instant createdAt
) {}
