package com.reportplatform.core.reportdefinition.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReportDefinitionSummaryResponse(
        UUID id, UUID tenantId, String reportCode, String name,
        int totalVersions, Integer publishedVersionNumber,
        Instant createdAt
) {}
