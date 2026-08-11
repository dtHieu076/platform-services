package com.reportplatform.core.reportdefinition.application.view;

import com.reportplatform.core.reportdefinition.domain.model.DefinitionStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReportDefinitionView(
        UUID id, UUID tenantId, String reportCode, String name, String description,
        DefinitionStatus status,
        List<VersionView> versions,
        Instant createdAt, Instant updatedAt
) {}
