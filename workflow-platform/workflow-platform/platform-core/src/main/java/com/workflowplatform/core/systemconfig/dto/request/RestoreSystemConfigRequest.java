package com.workflowplatform.core.systemconfig.dto.request;

import java.util.Map;

public record RestoreSystemConfigRequest(
    Map<String, Object> config, Boolean dryRun, String reason) {

  public RestoreSystemConfigRequest {
    config = config == null ? Map.of() : Map.copyOf(config);
  }
}
