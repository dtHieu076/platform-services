package com.workflowplatform.core.worker.dto.request;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record RefreshWorkerHeartbeatRequest(
    String workerId,
    UUID serviceId,
    UUID environmentId,
    Map<String, Object> metadata,
    Instant heartbeatAt) {

  public RefreshWorkerHeartbeatRequest {
    metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
  }
}
