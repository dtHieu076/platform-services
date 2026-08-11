package com.reportplatform.core.reportdefinition.application.view;

import com.reportplatform.core.reportdefinition.domain.model.DefinitionStatus;
import java.time.Instant;
import java.util.UUID;

public record ReportDefinitionSummaryView(
        UUID id, UUID tenantId, String reportCode, String name,
        DefinitionStatus status,
        int totalVersions, Integer publishedVersionNumber,
        Instant createdAt
) {}
