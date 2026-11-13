package com.workflowplatform.core.selfhealing.domain.incident.vo;

import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureSeverity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureType;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record DetectionSignal(
    FailureType type,
    UUID environmentId,
    UUID processInstanceId,
    UUID processDefinitionId,
    Integer processDefinitionVersion,
    String elementId,
    String jobType,
    String rawErrorMessage,
    String normalizedErrorClass,
    FailureSeverity severity,
    String errorCode,
    Map<String, Object> evidenceSummary,
    Instant occurredAt) {

  public DetectionSignal {
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(occurredAt, "occurredAt");
    evidenceSummary = evidenceSummary == null ? Map.of() : Map.copyOf(evidenceSummary);
    severity = severity == null ? FailureSeverity.MEDIUM : severity;
  }
}
