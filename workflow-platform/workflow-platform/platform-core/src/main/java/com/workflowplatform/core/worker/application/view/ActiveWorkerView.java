package com.workflowplatform.core.worker.application.view;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ActiveWorkerView(
        String workerId,
        UUID serviceId,
        UUID environmentId,
        String serviceName,
        List<String> grantedTopics,
        Integer maxJobs,
        Long jobTimeoutMs,
        Instant registeredAt,
        Map<String, Object> metadata,
        Instant lastHeartbeat) {
    public ActiveWorkerView {
        grantedTopics = grantedTopics == null ? List.of() : List.copyOf(grantedTopics);
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}
