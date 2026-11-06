package com.workflowplatform.core.selfhealing.domain.vo;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;

public record ExecutionContext(
    UUID environmentId, FailureEntity failure, UUID actorId, Map<String, Object> params) {

  public ExecutionContext {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(failure, "failure");
    params = params == null ? Map.of() : Map.copyOf(params);
  }
}
