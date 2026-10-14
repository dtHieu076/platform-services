package com.workflowplatform.core.processinstance.mapper;

import com.workflowplatform.core.incident.entity.IncidentEntity;
import com.workflowplatform.core.job.entity.JobEntity;
import com.workflowplatform.core.processinstance.dto.response.AdminActionItemResponse;
import com.workflowplatform.core.processinstance.dto.response.ElementHistoryResponse;
import com.workflowplatform.core.processinstance.dto.response.IncidentHistoryResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceDetailResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceElementResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceHistoryResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceIncidentResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceJobResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceListItemResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstancePageResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceSummaryResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceTimelineResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceVariableResponse;
import com.workflowplatform.core.processinstance.dto.response.RelatedJobResponse;
import com.workflowplatform.core.processinstance.dto.response.TimelineEventResponse;
import com.workflowplatform.core.processinstance.dto.response.VariableHistoryResponse;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceElementEntity;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceTimelineEventEntity;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceVariableEntity;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ProcessInstanceMapper {

  private ProcessInstanceMapper() {}

  // ============================================================
  // 1. BASIC RESPONSES
  // ============================================================

  public static ProcessInstanceResponse toResponse(ProcessInstanceEntity entity) {
    if (entity == null) {
      return null;
    }
    return new ProcessInstanceResponse(
        entity.getId(),
        entity.getZeebeProcessInstanceKey(),
        entity.getProcessDefinitionId(),
        entity.getProcessKey(),
        entity.getProcessVersion(),
        entity.getBusinessKey(),
        entity.getStatus(),
        entity.getStartedByType(),
        entity.getStartTime(),
        entity.getEndTime());
  }

  public static ProcessInstanceListItemResponse toListItem(
      ProcessInstanceEntity entity,
      String processName,
      String startedByName,
      int openIncidentCount) {

    if (entity == null) {
      return null;
    }
    return new ProcessInstanceListItemResponse(
        entity.getId(),
        entity.getZeebeProcessInstanceKey(),
        entity.getProcessDefinitionId(),
        entity.getProcessKey(),
        processName,
        entity.getProcessVersion(),
        entity.getBusinessKey(),
        entity.getStatus(),
        entity.getStartedByType(),
        startedByName,
        openIncidentCount,
        entity.getStartTime(),
        entity.getEndTime());
  }

  public static ProcessInstancePageResponse toPage(
      List<ProcessInstanceListItemResponse> items, long totalItems, int page, int pageSize) {

    return new ProcessInstancePageResponse(items, totalItems, page, pageSize);
  }

  public static ProcessInstanceSummaryResponse toSummary(
      ProcessInstanceEntity entity, int activeElementsCount, int openIncidentsCount) {

    if (entity == null) {
      return null;
    }
    return new ProcessInstanceSummaryResponse(
        entity.getId(),
        entity.getStatus(),
        activeElementsCount,
        openIncidentsCount,
        entity.getEndTime());
  }

  public static ProcessInstanceDetailResponse toDetail(
      ProcessInstanceEntity entity,
      String processName,
      String startedByName,
      List<ProcessInstanceElementResponse> activeElements,
      List<ProcessInstanceVariableResponse> variables,
      List<ProcessInstanceJobResponse> activeJobs,
      List<ProcessInstanceIncidentResponse> openIncidents) {

    if (entity == null) {
      return null;
    }
    return new ProcessInstanceDetailResponse(
        entity.getId(),
        entity.getZeebeProcessInstanceKey(),
        entity.getProcessDefinitionId(),
        entity.getProcessKey(),
        processName,
        entity.getProcessVersion(),
        entity.getBusinessKey(),
        entity.getStatus(),
        entity.getStartedByType(),
        startedByName,
        entity.getStartTime(),
        entity.getEndTime(),
        entity.getTerminateReason(),
        activeElements,
        variables,
        activeJobs,
        openIncidents);
  }

  public static ProcessInstanceHistoryResponse toHistory(
      ProcessInstanceEntity entity,
      List<ElementHistoryResponse> elementHistory,
      List<VariableHistoryResponse> variableHistory,
      List<IncidentHistoryResponse> incidentHistory,
      List<AdminActionItemResponse> adminActions,
      boolean truncated) {

    if (entity == null) {
      return null;
    }
    return new ProcessInstanceHistoryResponse(
        entity.getId(),
        entity.getProcessKey(),
        entity.getBusinessKey(),
        entity.getStartTime(),
        entity.getEndTime(),
        entity.getStatus(),
        elementHistory,
        variableHistory,
        incidentHistory,
        adminActions,
        truncated);
  }

  public static ProcessInstanceTimelineResponse toTimeline(
      UUID instanceId, List<TimelineEventResponse> items, long totalItems, int page, int pageSize) {

    return new ProcessInstanceTimelineResponse(instanceId, items, totalItems, page, pageSize);
  }

  // ============================================================
  // 2. CHILD ENTITY RESPONSES
  // ============================================================

  public static ProcessInstanceElementResponse toElementResponse(
      ProcessInstanceElementEntity element) {

    if (element == null) {
      return null;
    }
    return new ProcessInstanceElementResponse(
        element.getElementInstanceKey(),
        element.getElementId(),
        element.getElementName(),
        element.getElementType(),
        element.getState(),
        element.getActivatedAt(),
        element.getCompletedAt());
  }

  public static ProcessInstanceVariableResponse toVariableResponse(
      ProcessInstanceVariableEntity variable) {

    if (variable == null) {
      return null;
    }
    return new ProcessInstanceVariableResponse(
        variable.getVariableName(),
        variable.getValue(),
        variable.getScopeElementInstanceKey(),
        variable.getUpdatedAt(),
        categorize(variable.getVariableName()));
  }

  public static TimelineEventResponse toTimelineEventResponse(
      ProcessInstanceTimelineEventEntity entity) {

    if (entity == null) {
      return null;
    }
    return new TimelineEventResponse(
        entity.getId(),
        entity.getOccurredAt(),
        entity.getEventType(),
        entity.getSource(),
        entity.getActorType(),
        entity.getActorId(),
        entity.getWorkerInstanceId(),
        entity.getWorkerServiceId(),
        entity.getWorkerServiceName(),
        entity.getElementId(),
        entity.getElementName(),
        entity.getElementInstanceKey(),
        entity.getJobKey(),
        entity.getTopicName(),
        entity.getVariablesReceived(),
        entity.getVariablesEmitted(),
        entity.getErrorCode(),
        entity.getErrorMessage(),
        entity.getDurationMs(),
        entity.getCorrelationId(),
        entity.getRequestId(),
        entity.getMetadata());
  }

  // ============================================================
  // 3. CROSS-MODULE RESPONSES (job, incident)
  // ============================================================

  public static ProcessInstanceJobResponse toJobResponse(JobEntity job) {
    if (job == null) {
      return null;
    }
    return new ProcessInstanceJobResponse(
        job.getId(),
        job.getZeebeJobKey(),
        job.getTopicName(),
        job.getProcessInstanceId(),
        job.effectiveElementId(),
        job.getElementName(),
        job.getStatus(),
        job.getLockedByServiceId(),
        job.getLockedByServiceName(),
        job.getWorkerInstanceId(),
        job.getLockExpiryTime(),
        job.getRetryRemaining(),
        job.getCreatedAt());
  }

  public static RelatedJobResponse toRelatedJobResponse(JobEntity job) {
    if (job == null) {
      return null;
    }
    return new RelatedJobResponse(
        job.getId(),
        job.getZeebeJobKey(),
        job.getTopicName(),
        job.getStatus(),
        job.getWorkerInstanceId(),
        job.getRetryCount(),
        job.getRetryRemaining(),
        job.getProcessingDurationMs(),
        job.getErrorMessage());
  }

  public static ProcessInstanceIncidentResponse toIncidentResponse(IncidentEntity incident) {

    if (incident == null) {
      return null;
    }
    return new ProcessInstanceIncidentResponse(
        incident.getId(),
        incident.getIncidentType(),
        incident.getIncidentMessage(),
        incident.getStatus(),
        incident.getCreatedAt());
  }

  public static IncidentHistoryResponse toIncidentHistoryResponse(
      IncidentEntity incident, String elementName) {

    if (incident == null) {
      return null;
    }
    return new IncidentHistoryResponse(
        incident.getId(),
        incident.getIncidentType(),
        incident.getIncidentMessage(),
        incident.getStatus(),
        incident.getRetryAttempts(),
        incident.getResolvedAt(),
        incident.getResolutionNote(),
        incident.getElementInstanceKey(),
        incident.getElementId(),
        elementName);
  }

  // ============================================================
  // 4. HISTORY PROJECTIONS
  // ============================================================

  public static ElementHistoryResponse toElementHistory(
      ProcessInstanceElementEntity element,
      JobEntity relatedJob,
      String assigneeServiceName,
      Map<String, Object> inputVariables,
      Map<String, Object> outputVariables,
      List<UUID> relatedIncidentIds,
      Long durationMs,
      UUID workerServiceId,
      String workerVersion) {

    if (element == null) {
      return null;
    }
    return new ElementHistoryResponse(
        element.getElementInstanceKey(),
        element.getElementId(),
        element.getElementName(),
        element.getElementType(),
        element.getState(),
        element.getActivatedAt(),
        element.getCompletedAt(),
        assigneeServiceName,
        relatedJob == null ? null : relatedJob.getWorkerInstanceId(),
        durationMs,
        inputVariables,
        outputVariables,
        toRelatedJobResponse(relatedJob),
        relatedIncidentIds,
        workerServiceId,
        workerVersion);
  }

  public static VariableHistoryResponse toVariableHistory(
      ProcessInstanceVariableEntity variable, String sourceElementId) {

    if (variable == null) {
      return null;
    }
    return new VariableHistoryResponse(
        variable.getVariableName(),
        null,
        unwrapZeebeValue(variable.getValue()),
        null,
        null,
        variable.getUpdatedAt(),
        variable.getScopeElementInstanceKey(),
        sourceElementId);
  }

  private static Object unwrapZeebeValue(Object value) {
    if (value instanceof Map<?, ?> map && map.size() == 1 && map.containsKey("value")) {
      return map.get("value");
    }
    return value;
  }

  private static final java.util.regex.Pattern SENSITIVE_PATTERN =
      java.util.regex.Pattern.compile(
          "(?i).*(password|token|secret|ssn|credit|auth|api[_-]?key).*");

  private static String categorize(String variableName) {
    if (variableName == null) return "business";
    if (variableName.startsWith("_")) return "technical";
    if (SENSITIVE_PATTERN.matcher(variableName).matches()) return "sensitive";
    return "business";
  }
}
