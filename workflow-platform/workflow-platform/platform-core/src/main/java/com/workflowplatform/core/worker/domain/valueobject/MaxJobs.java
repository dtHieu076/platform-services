package com.workflowplatform.core.worker.domain.valueobject;

public record MaxJobs(Integer value) {
    public MaxJobs {
        if (value != null && value < 0) {
            throw new IllegalArgumentException("MAX_JOBS_NEGATIVE");
        }
    }
    public static MaxJobs of(Integer value) { return new MaxJobs(value); }
}
