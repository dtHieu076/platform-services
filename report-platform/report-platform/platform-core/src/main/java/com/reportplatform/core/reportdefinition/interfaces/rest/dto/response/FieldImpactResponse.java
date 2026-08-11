package com.reportplatform.core.reportdefinition.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.reportdefinition.application.view.ImpactVerdict;
import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FieldImpactResponse(
        UUID definitionId, UUID versionId, String fieldName,
        boolean fieldExists, Integer deprecatedSinceVersion,
        boolean fieldUsageTraceable,
        Long fieldUsedJobs, Long fieldDeclaredJobs, Instant fieldLastUsedAt,
        ImpactVerdict verdict, String message
) {}
