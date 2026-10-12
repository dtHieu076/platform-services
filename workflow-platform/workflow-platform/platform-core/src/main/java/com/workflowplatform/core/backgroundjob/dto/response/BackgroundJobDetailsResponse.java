package com.workflowplatform.core.backgroundjob.dto.response;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record BackgroundJobDetailsResponse(
    UUID id,
    String jobType,
    String status,
    int matchedCount,
    int affectedCount,
    int failedCount,
    double progress,
    String errorMessage,
    Instant createdAt,
    Instant startedAt,
    Instant completedAt,
    Map<String, Object> result) {

  public BackgroundJobDetailsResponse {
    result = result == null ? Map.of() : Map.copyOf(result);
  }
}
