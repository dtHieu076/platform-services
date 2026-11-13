package com.workflowplatform.core.selfhealing.domain.incident.vo;

import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record ExecutionContext(
    UUID environmentId, FailureEntity failure, UUID actorId, Map<String, Object> params) {

  public ExecutionContext {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(failure, "failure");
    params = params == null ? Map.of() : Map.copyOf(params);
  }
}
