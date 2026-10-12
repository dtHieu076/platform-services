package com.workflowplatform.core.systemconfig.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SystemConfigUpdateResponse(
    List<String> updatedKeys,
    ConnectionTestResult connectionTestResult,
    UUID updatedBy,
    Instant updatedAt) {

  public SystemConfigUpdateResponse {
    updatedKeys = updatedKeys == null ? List.of() : List.copyOf(updatedKeys);
  }

  public record ConnectionTestResult(
      boolean required, boolean success, Integer latencyMs, String error) {}
}
