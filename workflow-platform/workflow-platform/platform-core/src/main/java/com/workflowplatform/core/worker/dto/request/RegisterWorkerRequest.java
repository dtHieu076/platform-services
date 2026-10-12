package com.workflowplatform.core.worker.dto.request;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RegisterWorkerRequest(
    String workerId,
    UUID serviceId,
    UUID environmentId,
    String serviceName,
    List<String> grantedTopics,
    Integer maxJobs,
    Long jobTimeoutMs,
    Map<String, Object> metadata,
    Instant registeredAt) {

  public RegisterWorkerRequest {
    grantedTopics = grantedTopics == null ? List.of() : List.copyOf(grantedTopics);
    metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
  }
}
