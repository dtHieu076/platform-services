package com.reportplatform.core.reportdefinition.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.reportdefinition.application.view.ImpactVerdict;
import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DefinitionVersionImpactResponse(
        UUID definitionId, UUID versionId, boolean jobDataAvailable,
        long totalJobs, long distinctConsumers, long pinnedConsumers, long runningJobs,
        Instant lastSubmittedAt, ImpactVerdict verdict, String message
) {}
