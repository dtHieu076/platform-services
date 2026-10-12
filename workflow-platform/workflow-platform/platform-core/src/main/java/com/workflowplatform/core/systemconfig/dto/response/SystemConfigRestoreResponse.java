package com.workflowplatform.core.systemconfig.dto.response;

import java.util.Map;

public record SystemConfigRestoreResponse(Map<String, Object> values) {

  public SystemConfigRestoreResponse {
    values = values == null ? Map.of() : Map.copyOf(values);
  }
}
