package com.workflowplatform.core.worker.application.command;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RegisterWorkerCommand(
        String workerId,
        UUID serviceId,
        UUID environmentId,
        String serviceName,
        List<String> grantedTopics,
        Integer maxJobs,
        Long jobTimeoutMs,
        Map<String, Object> metadata,
        Instant registeredAt) {
    public RegisterWorkerCommand {
        grantedTopics = grantedTopics == null ? List.of() : List.copyOf(grantedTopics);
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}
