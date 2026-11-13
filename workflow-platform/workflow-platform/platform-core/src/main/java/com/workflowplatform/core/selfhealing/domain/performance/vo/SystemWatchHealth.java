package com.workflowplatform.core.selfhealing.domain.performance.vo;

import java.time.Instant;

public record SystemWatchHealth(
    Instant lastRunAt,
    Instant nextRunAt,
    RunStatus status,
    long totalElementsTracked,
    long totalElementsReady,
    long totalElementsLearning,
    long totalElementsStale,
    long activeAnomalies,
    int lastRunElementsScanned,
    int lastRunInsightsCreated,
    int lastRunElementsFailed,
    String lastRunError) {

  public enum RunStatus {
    /** Có run trong vòng 2× interval và không lỗi. */
    HEALTHY,
    /** Run cuối đã lâu hơn 2× interval (scheduler có thể die). */
    STALE,
    /** Run cuối FAILED. */
    ERROR,
    /** Chưa có run nào — fresh install. */
    NEVER_RAN
  }
}
