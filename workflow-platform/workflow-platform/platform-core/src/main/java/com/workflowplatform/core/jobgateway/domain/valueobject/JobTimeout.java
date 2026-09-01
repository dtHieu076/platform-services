package com.workflowplatform.core.jobgateway.domain.valueobject;

public record JobTimeout(Long millis) {
    public static final long DEFAULT_MILLIS = 300_000L;

    public JobTimeout {
        millis = millis == null ? DEFAULT_MILLIS : millis;
        if (millis <= 0) {
            throw new IllegalArgumentException("jobTimeout must be positive");
        }
    }

    public static JobTimeout of(Long millis) {
        return new JobTimeout(millis);
    }
}
