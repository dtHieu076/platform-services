package com.workflowplatform.core.realtime.integration;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Port cho phép realtime module lấy snapshot worker đang active. Adapter nằm ở module worker để
 * tránh dependency ngược.
 */
public interface WorkerRosterPort {

  List<WorkerRosterEntry> findActiveByEnvironment(UUID environmentId);

  record WorkerRosterEntry(
      String workerId, UUID serviceId, List<String> grantedTopics, Instant lastHeartbeat) {

    public WorkerRosterEntry {
      grantedTopics = grantedTopics == null ? List.of() : List.copyOf(grantedTopics);
    }
  }
}
