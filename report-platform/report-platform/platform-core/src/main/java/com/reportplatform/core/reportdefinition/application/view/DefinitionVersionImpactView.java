package com.reportplatform.core.reportdefinition.application.view;

import java.time.Instant;
import java.util.UUID;

/** US-044 S1. pinnedConsumers = #1 chính xác (explicit_version_pin). */
public record DefinitionVersionImpactView(
        UUID definitionId, UUID versionId, boolean jobDataAvailable,
        long totalJobs, long distinctConsumers, long pinnedConsumers, long runningJobs,
        Instant lastSubmittedAt, ImpactVerdict verdict, String message
) {}
