package com.workflowplatform.core.integration.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ServiceLiveStatsResponse(
    Instant timestamp,
    ServiceRef service,
    CoreLiveStats core,
    List<WorkerLiveStats> workers,
    List<TopicLiveStats> topics,
    Summary24h summary24h) {

  public ServiceLiveStatsResponse {
    workers = workers == null ? List.of() : List.copyOf(workers);

    topics = topics == null ? List.of() : List.copyOf(topics);
  }

  public record ServiceRef(
      UUID id, String name, String displayName, String status, List<TopicRef> listenedTopics) {

    public ServiceRef {
      listenedTopics = listenedTopics == null ? List.of() : List.copyOf(listenedTopics);
    }
  }

  public record TopicRef(UUID topicId, String topicName) {}

  public record CoreLiveStats(
      int workerOnlineCount,
      int workerRegisteredCount,
      int totalCapacity,
      int totalInFlight,
      int availableSlots,
      long pendingJobs,
      Instant oldestPendingCreatedAt) {}

  public record WorkerLiveStats(
      String workerId,
      int maxJobs,
      int inFlight,
      Map<String, Integer> inFlightByTopic,
      List<String> listenedTopics,
      Instant lastHeartbeat,
      String version,
      String zone,
      Instant startedAt,
      Instant oldestActiveLockedAt,
      long completed60s,
      long failed60s,
      Double avgDurationMs60s,
      Integer p95DurationMs60s,
      long unresolvedIncidentCount,
      List<UUID> recentIncidentIds) {

    public WorkerLiveStats {
      inFlightByTopic = inFlightByTopic == null ? Map.of() : Map.copyOf(inFlightByTopic);

      listenedTopics = listenedTopics == null ? List.of() : List.copyOf(listenedTopics);

      recentIncidentIds = recentIncidentIds == null ? List.of() : List.copyOf(recentIncidentIds);
    }
  }

  public record TopicLiveStats(
      UUID topicId,
      String topicName,
      int inFlight,
      long pending,
      long completed60s,
      long failed60s,
      Double avgDurationMs) {}

  public record Summary24h(long completed, long failed, double successRate, Double avgDurationMs) {}
}
