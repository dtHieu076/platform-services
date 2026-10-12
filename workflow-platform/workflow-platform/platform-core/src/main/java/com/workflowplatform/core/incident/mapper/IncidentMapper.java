package com.workflowplatform.core.incident.mapper;

import com.workflowplatform.core.incident.dto.response.IncidentCommentResponse;
import com.workflowplatform.core.incident.dto.response.IncidentDetailResponse;
import com.workflowplatform.core.incident.dto.response.IncidentListItemResponse;
import com.workflowplatform.core.incident.dto.response.IncidentLookupResponse;
import com.workflowplatform.core.incident.dto.response.RelatedJobResponse;
import com.workflowplatform.core.incident.dto.response.ResolveIncidentResponse;
import com.workflowplatform.core.incident.dto.response.RetryIncidentResponse;
import com.workflowplatform.core.incident.entity.IncidentCommentEntity;
import com.workflowplatform.core.incident.entity.IncidentEntity;
import java.util.List;

public final class IncidentMapper {

  private IncidentMapper() {}

  // ============================================================
  // INCIDENT
  // ============================================================

  public static IncidentDetailResponse toDetail(
      IncidentEntity entity,
      String processKey,
      String topicName,
      String elementName,
      String resolvedByName,
      List<IncidentCommentResponse> comments,
      RelatedJobResponse relatedJob) {

    if (entity == null) {
      return null;
    }
    return new IncidentDetailResponse(
        entity.getId(),
        entity.getZeebeIncidentKey(),
        entity.getProcessInstanceId(),
        processKey,
        topicName,
        entity.getElementInstanceKey(),
        entity.getElementId(),
        elementName,
        entity.getIncidentType(),
        entity.getIncidentMessage(),
        entity.getStatus(),
        entity.getRetryAttempts(),
        entity.getLastRetryAt(),
        entity.getResolvedAt(),
        resolvedByName,
        entity.getResolutionNote(),
        comments,
        relatedJob,
        entity.getCreatedAt());
  }

  public static IncidentListItemResponse toListItem(
      IncidentEntity entity,
      String processKey,
      String processName,
      String topicName,
      String elementName,
      String resolvedByName) {

    if (entity == null) {
      return null;
    }
    return new IncidentListItemResponse(
        entity.getId(),
        entity.getZeebeIncidentKey(),
        entity.getProcessInstanceId(),
        processKey,
        processName,
        topicName,
        elementName,
        entity.getIncidentType(),
        entity.getIncidentMessage(),
        entity.getStatus(),
        entity.getRetryAttempts(),
        entity.getLastRetryAt(),
        entity.getResolvedAt(),
        resolvedByName,
        entity.getResolutionNote(),
        entity.getCreatedAt());
  }

  public static IncidentLookupResponse toLookup(IncidentEntity entity) {
    if (entity == null) {
      return null;
    }
    return new IncidentLookupResponse(
        entity.getId(), entity.getIncidentType(), entity.getStatus(), entity.getCreatedAt());
  }

  // ============================================================
  // COMMAND RESULTS
  // ============================================================

  public static ResolveIncidentResponse toResolveResponse(IncidentEntity entity) {
    if (entity == null) {
      return null;
    }
    return new ResolveIncidentResponse(
        entity.getId(), entity.getStatus(), entity.getResolvedAt(), entity.getResolvedBy());
  }

  public static RetryIncidentResponse toRetryResponse(IncidentEntity entity) {
    if (entity == null) {
      return null;
    }
    return new RetryIncidentResponse(
        entity.getId(), entity.getRetryAttempts(), entity.getLastRetryAt());
  }

  // ============================================================
  // COMMENT
  // ============================================================

  public static IncidentCommentResponse toComment(
      IncidentCommentEntity entity, String createdByName) {

    if (entity == null) {
      return null;
    }
    return new IncidentCommentResponse(
        entity.getId(),
        entity.getIncidentId(),
        entity.getContent(),
        entity.getCreatedBy(),
        createdByName,
        entity.getCreatedAt());
  }
}
