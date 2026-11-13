package com.workflowplatform.core.selfhealing.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PerformanceWatchContracts {

  private PerformanceWatchContracts() {}

  public record WatchElementResponse(
      UUID processDefinitionId,
      String processKey,
      String processName,
      String elementId,
      String elementName,
      String jobType,
      String status,
      long bucketCount,
      Instant learningSince,
      Instant lastBucketAt,
      UUID currentInsightId,
      Instant lastInsightAt,
      long hoursToReady,
      long bucketsToReady) {}

  public record WatchlistResponse(List<WatchElementResponse> elements) {
    public WatchlistResponse {
      elements = elements == null ? List.of() : List.copyOf(elements);
    }
  }

  public record HealthResponse(
      Instant lastRunAt,
      Instant nextRunAt,
      String status,
      long totalElementsTracked,
      long totalElementsReady,
      long totalElementsLearning,
      long totalElementsStale,
      long activeAnomalies,
      int lastRunElementsScanned,
      int lastRunInsightsCreated,
      int lastRunElementsFailed,
      String lastRunError) {}
}
