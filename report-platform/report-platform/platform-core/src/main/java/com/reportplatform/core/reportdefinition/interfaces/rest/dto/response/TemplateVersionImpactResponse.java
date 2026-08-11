package com.reportplatform.core.reportdefinition.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.reportdefinition.application.view.ImpactVerdict;
import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TemplateVersionImpactResponse(
        UUID templateId, int versionNumber, boolean templateVersionExists, String checksum,
        long definitionsReferencing, boolean jobDataAvailable,
        long totalJobs, long runningJobs, Instant lastSubmittedAt,
        ImpactVerdict verdict, String message
) {}
