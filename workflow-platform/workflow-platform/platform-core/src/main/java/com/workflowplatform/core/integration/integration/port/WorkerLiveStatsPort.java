package com.workflowplatform.core.integration.integration.port;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Port cho module jobgateway cung cấp số liệu live của worker cho module integration.
 *
 * <p>Nguồn dữ liệu: {@code WorkerSessionRegistry} (in-memory) + {@code WorkerRepository}. Không
 * persist vào DB — đây là snapshot runtime.
 */
public interface WorkerLiveStatsPort {

  LiveStats liveStats(String serviceId);

  record LiveStats(CoreStats core, List<WorkerStats> workers) {
    public LiveStats {
      workers = workers == null ? List.of() : List.copyOf(workers);
    }
  }

  record CoreStats(
      int workerOnlineCount, int workerRegisteredCount, int totalCapacity, int totalInFlight) {}

  record WorkerStats(
      String workerId,
      int maxJobs,
      int inFlight,
      Map<String, Integer> inFlightByTopic,
      List<String> listenedTopics,
      Instant lastHeartbeat,
      String version,
      String zone,
      Instant startedAt) {

    public WorkerStats {
      inFlightByTopic = inFlightByTopic == null ? Map.of() : Map.copyOf(inFlightByTopic);

      listenedTopics = listenedTopics == null ? List.of() : List.copyOf(listenedTopics);
    }
  }
}
