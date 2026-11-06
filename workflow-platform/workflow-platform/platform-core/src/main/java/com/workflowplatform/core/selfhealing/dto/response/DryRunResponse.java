package com.workflowplatform.core.selfhealing.dto.response;

import java.util.Map;

public record DryRunResponse(
    String actionType,
    Map<String, Object> params,
    String decision,
    String reason,
    boolean autoExecutable) {

  public DryRunResponse {
    params = params == null ? Map.of() : Map.copyOf(params);
  }
}
