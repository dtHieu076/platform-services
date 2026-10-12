package com.workflowplatform.core.systemconfig.dto.response;

import java.time.Instant;
import java.util.Map;

public record SystemConfigExportResponse(Map<String, Object> config, Instant exportedAt) {

  public SystemConfigExportResponse {
    config = config == null ? Map.of() : Map.copyOf(config);
  }
}
