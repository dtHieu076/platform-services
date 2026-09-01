package com.workflowplatform.core.worker.domain.valueobject;

public record JobTimeoutMs(Long value) {
    public JobTimeoutMs {
        if (value != null && value < 0) {
            throw new IllegalArgumentException("JOB_TIMEOUT_MS_NEGATIVE");
        }
    }
    public static JobTimeoutMs of(Long value) { return new JobTimeoutMs(value); }
}
