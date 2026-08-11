package com.reportplatform.core.reportdefinition.application.view;

import java.time.Instant;
import java.util.UUID;

/** US-044 S3 (#3 theo template version). templateVersionExists=false nếu version không tồn tại. */
public record TemplateVersionImpactView(
        UUID templateId, int versionNumber, boolean templateVersionExists, String checksum,
        long definitionsReferencing,
        boolean jobDataAvailable, long totalJobs, long runningJobs, Instant lastSubmittedAt,
        ImpactVerdict verdict, String message
) {}
