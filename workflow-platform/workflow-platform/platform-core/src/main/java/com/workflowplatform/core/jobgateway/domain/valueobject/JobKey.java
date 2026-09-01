package com.workflowplatform.core.jobgateway.domain.valueobject;

public record JobKey(Long value) {
    public JobKey {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("jobKey must be positive");
        }
    }

    public static JobKey of(Long value) {
        return new JobKey(value);
    }
}
