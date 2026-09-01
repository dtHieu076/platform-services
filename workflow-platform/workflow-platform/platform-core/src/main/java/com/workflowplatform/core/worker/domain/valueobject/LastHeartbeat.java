package com.workflowplatform.core.worker.domain.valueobject;

import java.time.Instant;

public record LastHeartbeat(Instant value) {
    public static LastHeartbeat of(Instant value) { return value == null ? null : new LastHeartbeat(value); }
}
