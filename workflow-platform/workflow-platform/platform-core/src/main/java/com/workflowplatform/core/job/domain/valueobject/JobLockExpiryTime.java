package com.workflowplatform.core.job.domain.valueobject;

import java.time.Instant;

public record JobLockExpiryTime(Instant value) {
    public static JobLockExpiryTime of(Instant value) {
        return new JobLockExpiryTime(value);
    }
}
