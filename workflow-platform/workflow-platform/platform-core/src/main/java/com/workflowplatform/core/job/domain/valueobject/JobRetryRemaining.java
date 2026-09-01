package com.workflowplatform.core.job.domain.valueobject;

public record JobRetryRemaining(Integer value) {
    public JobRetryRemaining {
        if (value != null && value < 0) {
            throw new IllegalArgumentException("JOB_RETRY_REMAINING_NEGATIVE");
        }
    }

    public static JobRetryRemaining of(Integer value) {
        return new JobRetryRemaining(value);
    }
}
