package com.workflowplatform.core.processinstance.interfaces.rest.mapper;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceHistoryQuery;
import com.workflowplatform.core.processinstance.application.view.*;
import com.workflowplatform.core.processinstance.interfaces.rest.response.*;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ProcessInstanceHistoryRestMapper {

  public GetProcessInstanceHistoryQuery toQuery(
      UUID environmentId, UUID processInstanceId, ActorPrincipal actor) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(processInstanceId, "processInstanceId is required");
    Objects.requireNonNull(actor, "actor is required");

    return new GetProcessInstanceHistoryQuery(
        environmentId, processInstanceId, actor.teamScopeIds(), actor.isPlatformAdmin());
  }

  public ProcessInstanceHistoryResponse toResponse(ProcessInstanceHistoryView v) {
    Objects.requireNonNull(v, "view is required");

    return new ProcessInstanceHistoryResponse(
        v.instanceId(),
        v.processKey(),
        v.businessKey(),
        v.startTime(),
        v.endTime(),
        v.status(),
        toElements(v.elementHistory()),
        toVariables(v.variableHistory()),
        toIncidents(v.incidentHistory()),
        toAdminActions(v.adminActions()),
        v.truncated());
  }

  private List<ElementHistoryResponse> toElements(List<ElementHistoryView> src) {
    if (src == null || src.isEmpty()) return List.of();
    return src.stream()
        .map(
            e ->
                new ElementHistoryResponse(
                    e.elementInstanceKey(),
                    e.elementId(),
                    e.elementName(),
                    e.elementType(),
                    e.state(),
                    e.enteredAt(),
                    e.exitedAt(),
                    e.assigneeServiceName(),
                    e.workerInstanceId(),
                    e.durationMs(),
                    e.inputVariables(),
                    e.outputVariables(),
                    toRelatedJob(e.relatedJob()),
                    e.relatedIncidentIds()))
        .toList();
  }

  private RelatedJobResponse toRelatedJob(RelatedJobView src) {
    if (src == null) return null;
    return new RelatedJobResponse(
        src.jobId(),
        src.zeebeJobKey(),
        src.status(),
        src.workerInstanceId(),
        src.retryCount(),
        src.processingDurationMs(),
        src.errorMessage());
  }

  private List<VariableHistoryResponse> toVariables(List<VariableHistoryView> src) {
    if (src == null || src.isEmpty()) return List.of();
    return src.stream()
        .map(
            v ->
                new VariableHistoryResponse(
                    v.variableName(),
                    v.oldValue(),
                    v.newValue(),
                    v.changeReason(),
                    v.changedBy(),
                    v.changedAt(),
                    v.scopeElementInstanceKey(),
                    v.sourceElementId()))
        .toList();
  }

  private List<IncidentHistoryResponse> toIncidents(List<IncidentHistoryView> src) {
    if (src == null || src.isEmpty()) return List.of();
    return src.stream()
        .map(
            i ->
                new IncidentHistoryResponse(
                    i.incidentId(),
                    i.incidentType(),
                    i.incidentMessage(),
                    i.status(),
                    i.retryAttempts(),
                    i.resolvedAt(),
                    i.resolutionNote(),
                    i.elementInstanceKey(),
                    i.elementId(),
                    i.elementName()))
        .toList();
  }

  private List<AdminActionItemResponse> toAdminActions(List<AdminActionItemView> src) {
    if (src == null || src.isEmpty()) return List.of();
    return src.stream()
        .map(
            a ->
                new AdminActionItemResponse(
                    a.action(), a.description(), a.performedBy(), a.performedAt(), a.reason()))
        .toList();
  }
}
