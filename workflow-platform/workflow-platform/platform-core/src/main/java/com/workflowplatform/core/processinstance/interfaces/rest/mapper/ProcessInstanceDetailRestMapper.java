package com.workflowplatform.core.processinstance.interfaces.rest.mapper;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceDetailQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceDetailView;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceElementView;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceIncidentView;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceJobView;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceVariableView;
import com.workflowplatform.core.processinstance.interfaces.rest.response.ProcessInstanceDetailResponse;
import com.workflowplatform.core.processinstance.interfaces.rest.response.ProcessInstanceElementResponse;
import com.workflowplatform.core.processinstance.interfaces.rest.response.ProcessInstanceIncidentResponse;
import com.workflowplatform.core.processinstance.interfaces.rest.response.ProcessInstanceJobResponse;
import com.workflowplatform.core.processinstance.interfaces.rest.response.ProcessInstanceVariableResponse;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ProcessInstanceDetailRestMapper {

  public GetProcessInstanceDetailQuery toQuery(
      UUID environmentId,
      UUID processInstanceId,
      boolean includeVariables,
      boolean includeActiveElements,
      ActorPrincipal actor) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(processInstanceId, "processInstanceId is required");
    Objects.requireNonNull(actor, "actor is required");

    return new GetProcessInstanceDetailQuery(
        environmentId,
        processInstanceId,
        includeVariables,
        includeActiveElements,
        actor.teamScopeIds(),
        actor.isPlatformAdmin());
  }

  public ProcessInstanceDetailResponse toResponse(ProcessInstanceDetailView v) {
    Objects.requireNonNull(v, "view is required");
    return new ProcessInstanceDetailResponse(
        v.id(),
        v.zeebeProcessInstanceKey(),
        v.processDefinitionId(),
        v.processKey(),
        v.processName(),
        v.processVersion(),
        v.businessKey(),
        v.status(),
        v.startedByType(),
        v.startedByName(),
        v.startTime(),
        v.endTime(),
        v.terminateReason(),
        toElements(v.activeElements()),
        toVariables(v.variables()),
        toJobs(v.activeJobs()),
        toIncidents(v.openIncidents()));
  }

  private List<ProcessInstanceElementResponse> toElements(List<ProcessInstanceElementView> src) {
    if (src == null || src.isEmpty()) return List.of();
    return src.stream()
        .map(
            e ->
                new ProcessInstanceElementResponse(
                    e.elementInstanceKey(),
                    e.elementId(),
                    e.elementName(),
                    e.elementType(),
                    e.state(),
                    e.activatedAt(),
                    e.completedAt()))
        .toList();
  }

  private List<ProcessInstanceVariableResponse> toVariables(List<ProcessInstanceVariableView> src) {
    if (src == null || src.isEmpty()) return List.of();
    return src.stream()
        .map(
            v ->
                new ProcessInstanceVariableResponse(
                    v.variableName(), v.value(), v.scopeElementInstanceKey(), v.updatedAt()))
        .toList();
  }

  private List<ProcessInstanceJobResponse> toJobs(List<ProcessInstanceJobView> src) {
    if (src == null || src.isEmpty()) return List.of();
    return src.stream()
        .map(
            j ->
                new ProcessInstanceJobResponse(
                    j.jobId(),
                    j.zeebeJobKey(),
                    j.topicName(),
                    j.processInstanceId(),
                    j.elementId(),
                    j.elementName(),
                    j.status(),
                    j.lockedByServiceId(),
                    j.lockedByServiceName(),
                    j.workerInstanceId(),
                    j.lockExpiryTime(),
                    j.retryRemaining(),
                    j.createdAt()))
        .toList();
  }

  private List<ProcessInstanceIncidentResponse> toIncidents(List<ProcessInstanceIncidentView> src) {
    if (src == null || src.isEmpty()) return List.of();
    return src.stream()
        .map(
            i ->
                new ProcessInstanceIncidentResponse(
                    i.incidentId(), i.errorType(), i.errorMessage(), i.status(), i.createdAt()))
        .toList();
  }
}
