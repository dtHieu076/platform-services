package com.workflowplatform.core.jobgateway.domain.valueobject;

public record MaxJobs(Integer value) {
    public static final int DEFAULT_VALUE = 10;

    public MaxJobs {
        value = value == null ? DEFAULT_VALUE : value;
        if (value <= 0) {
            throw new IllegalArgumentException("maxJobs must be positive");
        }
    }

    public static MaxJobs of(Integer value) {
        return new MaxJobs(value);
    }
}
