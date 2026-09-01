package com.workflowplatform.core.job.domain.valueobject;

import java.time.Instant;

public record JobCreatedTimeRange(Instant from, Instant to) {
    public JobCreatedTimeRange {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("JOB_CREATED_RANGE_INVALID");
        }
    }
}
