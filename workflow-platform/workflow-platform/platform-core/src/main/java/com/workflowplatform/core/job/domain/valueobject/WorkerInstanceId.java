package com.workflowplatform.core.job.domain.valueobject;

public record WorkerInstanceId(String value) {
    public WorkerInstanceId {
        if (value != null) {
            value = value.trim();
            if (value.length() > 255) {
                throw new IllegalArgumentException("WORKER_INSTANCE_ID_TOO_LONG");
            }
        }
    }

    public static WorkerInstanceId of(String value) {
        return new WorkerInstanceId(value);
    }
}
