package com.reportplatform.core.reportdefinition.application.view;

import java.time.Instant;
import java.util.UUID;

public record ReportDefinitionSummaryView(
        UUID id, UUID tenantId, String reportCode, String name,
        int totalVersions, Integer publishedVersionNumber,
        Instant createdAt
) {}
