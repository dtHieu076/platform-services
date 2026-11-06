package com.workflowplatform.core.selfhealing.dto.request;

import java.util.Map;

public record ExecuteRemediationRequest(String actionType, Map<String, Object> params) {

  public ExecuteRemediationRequest {
    params = params == null ? Map.of() : Map.copyOf(params);
  }
}
