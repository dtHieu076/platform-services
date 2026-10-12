package com.workflowplatform.core.backgroundjob.dto.request;

import java.util.Map;

public record CreateBackgroundJobRequest(String jobType, Map<String, Object> payload) {
  public CreateBackgroundJobRequest {
    payload = payload == null ? Map.of() : Map.copyOf(payload);
  }
}
