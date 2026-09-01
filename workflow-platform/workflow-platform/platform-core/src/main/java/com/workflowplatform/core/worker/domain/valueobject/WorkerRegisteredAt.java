package com.workflowplatform.core.worker.domain.valueobject;

import java.time.Instant;

public record WorkerRegisteredAt(Instant value) {
    public static WorkerRegisteredAt of(Instant value) { return value == null ? null : new WorkerRegisteredAt(value); }
}
