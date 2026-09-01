package com.workflowplatform.core.worker.application.command;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record RefreshWorkerHeartbeatCommand(
        String workerId,
        UUID serviceId,
        UUID environmentId,
        Map<String, Object> metadata,
        Instant heartbeatAt) {
    public RefreshWorkerHeartbeatCommand {
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}
