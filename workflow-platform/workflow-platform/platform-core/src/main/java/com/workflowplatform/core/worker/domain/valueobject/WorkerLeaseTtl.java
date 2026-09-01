package com.workflowplatform.core.worker.domain.valueobject;

import java.time.Duration;
import java.util.Objects;

public record WorkerLeaseTtl(Duration value) {
    public static final Duration DEFAULT_VALUE = Duration.ofSeconds(60);

    public WorkerLeaseTtl {
        Objects.requireNonNull(value, "workerLeaseTtl");
        if (value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException("WORKER_LEASE_TTL_MUST_BE_POSITIVE");
        }
    }

    public static WorkerLeaseTtl of(Duration value) {
        return new WorkerLeaseTtl(value == null ? DEFAULT_VALUE : value);
    }
}
