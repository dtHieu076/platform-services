package com.workflowplatform.core.incident.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record IncidentDetailResponse(
    UUID id,
    Long zeebeIncidentKey,
    UUID processInstanceId,
    String processKey,
    String topicName,
    Long elementInstanceKey,
    String elementId,
    String elementName,
    String incidentType,
    String incidentMessage,
    String status,
    Integer retryAttempts,
    Instant lastRetryAt,
    Instant resolvedAt,
    String resolvedByName,
    String resolutionNote,
    List<IncidentCommentResponse> comments,
    RelatedJobResponse relatedJob,
    Instant createdAt) {

  public IncidentDetailResponse {
    comments = comments == null ? List.of() : List.copyOf(comments);
  }
}
