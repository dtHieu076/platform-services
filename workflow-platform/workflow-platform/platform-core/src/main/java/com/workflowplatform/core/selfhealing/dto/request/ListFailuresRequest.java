package com.workflowplatform.core.selfhealing.dto.request;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ListFailuresRequest(
    Integer page,
    Integer pageSize,
    List<String> status,
    List<String> severity,
    List<String> type,
    UUID processDefinitionId,
    String elementId,
    String jobType,
    String fingerprint,
    Instant detectedAfter,
    Instant detectedBefore) {

  public ListFailuresRequest {
    status = status == null ? List.of() : List.copyOf(status);
    severity = severity == null ? List.of() : List.copyOf(severity);
    type = type == null ? List.of() : List.copyOf(type);
  }

  public int safePage() {
    return page == null || page < 1 ? 1 : page;
  }

  public int safePageSize() {
    return pageSize == null || pageSize <= 0 ? 20 : Math.min(pageSize, 100);
  }
}
