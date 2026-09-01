package com.workflowplatform.core.worker.application.view;

import java.time.Instant;

public record WorkerHeartbeatView(
        boolean acknowledged,
        boolean requiresReregister,
        Instant lastHeartbeat
) {
    public static WorkerHeartbeatView acknowledged(Instant lastHeartbeat) {
        return new WorkerHeartbeatView(true, false, lastHeartbeat);
    }

    public static WorkerHeartbeatView notRegistered() {
        return new WorkerHeartbeatView(false, true, null);
    }
}