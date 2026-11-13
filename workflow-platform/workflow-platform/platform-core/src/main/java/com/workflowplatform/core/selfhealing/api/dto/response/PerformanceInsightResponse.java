package com.workflowplatform.core.selfhealing.api.dto.response;

import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceInsightEntity;
import java.time.Instant;
import java.util.UUID;

public record PerformanceInsightResponse(
    UUID id,
    UUID environmentId,
    String elementId,
    String processKey,
    String diagnosisType,
    String signalBreakdown,
    String topologyContext,
    String narrative,
    String suggestedActionType,
    String suggestedActionDetail,
    String status,
    Instant timeWindowStart,
    Instant timeWindowEnd,
    Instant createdAt,
    Instant lastSeenAt) {
  public static PerformanceInsightResponse from(PerformanceInsightEntity e) {
    return new PerformanceInsightResponse(
        e.getId(),
        e.getEnvironmentId(),
        e.getElementId(),
        e.getProcessKey(),
        e.getDiagnosisType().name(),
        e.getSignalBreakdown(),
        e.getTopologyContext(),
        e.getNarrative(),
        e.getSuggestedActionType(),
        e.getSuggestedActionDetail(),
        e.getStatus().name(),
        e.getTimeWindowStart(),
        e.getTimeWindowEnd(),
        e.getCreatedAt(),
        e.getLastSeenAt());
  }
}
