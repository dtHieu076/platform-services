package com.workflowplatform.core.worker.domain.valueobject;

public record WorkerId(String value) {
    public WorkerId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("WORKER_ID_REQUIRED");
        }
        value = value.trim();
        if (value.length() > 512) {
            throw new IllegalArgumentException("WORKER_ID_TOO_LONG");
        }
    }
    public static WorkerId of(String value) { return new WorkerId(value); }
}
