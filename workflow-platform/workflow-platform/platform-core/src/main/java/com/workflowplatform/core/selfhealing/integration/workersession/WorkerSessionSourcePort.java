package com.workflowplatform.core.selfhealing.integration.workersession;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkerSessionSourcePort {

  List<WorkerSnapshot> findActiveSessions(String serviceId);

  Optional<WorkerSnapshot> findByWorkerId(String workerId);

  record WorkerSnapshot(
      String workerId,
      UUID serviceId,
      UUID environmentId,
      String sdkVersion,
      List<String> grantedTopics,
      Instant registeredAt,
      Instant lastHeartbeat,
      boolean supportsContextPull) {
    public WorkerSnapshot {
      grantedTopics = grantedTopics == null ? List.of() : List.copyOf(grantedTopics);
    }
  }
}
