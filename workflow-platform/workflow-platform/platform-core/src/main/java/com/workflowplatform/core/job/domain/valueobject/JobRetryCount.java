package com.workflowplatform.core.job.domain.valueobject;

public record JobRetryCount(Integer value) {
    public JobRetryCount {
        if (value != null && value < 0) {
            throw new IllegalArgumentException("JOB_RETRY_COUNT_NEGATIVE");
        }
    }

    public static JobRetryCount of(Integer value) {
        return new JobRetryCount(value);
    }
}
