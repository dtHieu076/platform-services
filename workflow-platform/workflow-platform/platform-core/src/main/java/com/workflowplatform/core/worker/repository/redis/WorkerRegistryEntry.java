package com.workflowplatform.core.worker.repository.redis;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * DTO serialization cho Redis — giữ cấu trúc đơn giản, không có business logic. Được dùng trong
 * {@link RedisWorkerRepository}.
 */
public record WorkerRegistryEntry(
    String workerId,
    UUID serviceId,
    UUID environmentId,
    String serviceName,
    List<String> grantedTopics,
    Integer maxJobs,
    Long jobTimeoutMs,
    Instant registeredAt,
    Map<String, Object> metadata,
    Instant lastHeartbeat,
    Instant disconnectedAt) {

  public WorkerRegistryEntry {
    grantedTopics = grantedTopics == null ? List.of() : List.copyOf(grantedTopics);
    metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
  }
}
