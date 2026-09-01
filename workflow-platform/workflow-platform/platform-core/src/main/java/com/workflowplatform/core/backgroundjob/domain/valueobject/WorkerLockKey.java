package com.workflowplatform.core.backgroundjob.domain.valueobject;

public record WorkerLockKey(String value) {
    public WorkerLockKey { if (value != null && value.length() > 255) throw new IllegalArgumentException("WorkerLockKey too long"); }
    public static WorkerLockKey of(String value) { return new WorkerLockKey(value); }
}
