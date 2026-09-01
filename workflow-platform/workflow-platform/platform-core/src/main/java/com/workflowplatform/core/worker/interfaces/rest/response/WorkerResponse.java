package com.workflowplatform.core.worker.interfaces.rest.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record WorkerResponse(
    String workerId,
    UUID serviceId,
    String serviceName,
    List<String> grantedTopics,
    Integer maxJobs,
    Long jobTimeoutMs,
    Instant registeredAt,
    Map<String, Object> metadata,
    Instant lastHeartbeat) {
}
