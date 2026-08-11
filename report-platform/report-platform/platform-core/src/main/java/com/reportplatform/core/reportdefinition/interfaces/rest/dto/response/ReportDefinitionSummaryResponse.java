package com.reportplatform.core.reportdefinition.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.reportdefinition.domain.model.DefinitionStatus;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReportDefinitionSummaryResponse(
        UUID id, UUID tenantId, String reportCode, String name,
        DefinitionStatus status,
        int totalVersions, Integer publishedVersionNumber,
        Instant createdAt
) {}
