package com.workflowplatform.core.job.domain.valueobject;

public record JobProcessingDuration(Integer milliseconds) {
    public JobProcessingDuration {
        if (milliseconds != null && milliseconds < 0) {
            throw new IllegalArgumentException("JOB_PROCESSING_DURATION_NEGATIVE");
        }
    }

    public static JobProcessingDuration of(Integer milliseconds) {
        return new JobProcessingDuration(milliseconds);
    }
}
