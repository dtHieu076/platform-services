package com.workflowplatform.core.integration.integration.port;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IncidentLiveStatsPort {

  Map<String, WorkerIncidentStats> unresolvedByWorkers(
      UUID environmentId, UUID serviceId, Collection<String> workerIds);

  record WorkerIncidentStats(long unresolvedCount, List<UUID> recentIncidentIds) {

    public WorkerIncidentStats {
      recentIncidentIds = recentIncidentIds == null ? List.of() : List.copyOf(recentIncidentIds);
    }
  }
}
