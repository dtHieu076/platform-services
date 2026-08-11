package com.reportplatform.core.template.application.view;

import com.reportplatform.core.template.domain.model.TemplateComplexity;
import com.reportplatform.core.template.domain.model.TemplateVersionStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TemplateVersionView(
        UUID versionId,
        int versionNumber,
        TemplateVersionStatus status,
        String checksum,
        String storageKey,
        TemplateComplexity complexity,
        int subReportCount,
        List<TemplateParameterView> parameters,
        Instant createdAt
) {}
