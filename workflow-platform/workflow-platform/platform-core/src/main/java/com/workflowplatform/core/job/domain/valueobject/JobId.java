package com.workflowplatform.core.job.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record JobId(UUID value) {
    public JobId {
        Objects.requireNonNull(value, "jobId");
    }

    public static JobId of(UUID value) {
        return new JobId(value);
    }
}
