package com.workflowplatform.core.processdefinition.dto.response;

import java.util.List;
import java.util.UUID;

public record DeployFailureResponse(boolean success, List<String> errors, UUID agentReviewId) {

  public DeployFailureResponse {
    errors = errors == null ? List.of() : List.copyOf(errors);
  }

  public static DeployFailureResponse of(List<String> errors, UUID agentReviewId) {
    return new DeployFailureResponse(false, errors, agentReviewId);
  }
}
