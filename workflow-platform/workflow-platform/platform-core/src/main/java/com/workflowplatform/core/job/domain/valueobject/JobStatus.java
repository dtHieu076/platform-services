package com.workflowplatform.core.job.domain.valueobject;

import java.util.Locale;
import java.util.Set;

public record JobStatus(String value) {
    private static final Set<String> KNOWN = Set.of("pending", "locked", "completed", "failed", "incident", "cancelled");

    public JobStatus {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("JOB_STATUS_REQUIRED");
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!KNOWN.contains(value)) {
            throw new IllegalArgumentException("JOB_STATUS_UNKNOWN");
        }
    }

    public static JobStatus of(String value) {
        return new JobStatus(value);
    }
}
