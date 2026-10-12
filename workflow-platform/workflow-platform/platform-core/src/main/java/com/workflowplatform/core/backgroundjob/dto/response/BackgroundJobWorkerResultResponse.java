package com.workflowplatform.core.backgroundjob.dto.response;

import java.util.Map;
import java.util.UUID;

public record BackgroundJobWorkerResultResponse(
    UUID jobId, int affectedCount, int failedCount, Map<String, Object> result) {

  public BackgroundJobWorkerResultResponse {
    result = result == null ? Map.of() : Map.copyOf(result);
  }
}
