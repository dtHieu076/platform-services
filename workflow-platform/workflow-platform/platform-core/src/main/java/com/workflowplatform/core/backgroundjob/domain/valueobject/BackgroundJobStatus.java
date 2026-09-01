package com.workflowplatform.core.backgroundjob.domain.valueobject;

import java.util.Objects;

public record BackgroundJobStatus(String value) {
    public static final BackgroundJobStatus QUEUED = new BackgroundJobStatus("queued");
    public static final BackgroundJobStatus RUNNING = new BackgroundJobStatus("running");
    public static final BackgroundJobStatus COMPLETED = new BackgroundJobStatus("completed");
    public static final BackgroundJobStatus FAILED = new BackgroundJobStatus("failed");
    public static final BackgroundJobStatus CANCELLED = new BackgroundJobStatus("cancelled");

    public BackgroundJobStatus {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Background job status must not be blank");
        }
    }
}
