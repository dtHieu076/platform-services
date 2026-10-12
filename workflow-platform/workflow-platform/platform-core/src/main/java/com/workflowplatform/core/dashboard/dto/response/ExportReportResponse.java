package com.workflowplatform.core.dashboard.dto.response;

import java.util.Map;
import java.util.UUID;

public record ExportReportResponse(
    UUID backgroundJobId, String status, String downloadUrl, Map<String, Object> metadata) {

  public ExportReportResponse {
    metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
  }
}
