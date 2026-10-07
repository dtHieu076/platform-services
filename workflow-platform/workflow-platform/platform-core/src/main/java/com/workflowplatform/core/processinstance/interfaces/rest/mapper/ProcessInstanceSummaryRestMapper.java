package com.workflowplatform.core.processinstance.interfaces.rest.mapper;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceSummaryQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceSummaryView;
import com.workflowplatform.core.processinstance.interfaces.rest.response.ProcessInstanceSummaryResponse;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.util.Objects;
import java.util.UUID;

public final class ProcessInstanceSummaryRestMapper {

  public GetProcessInstanceSummaryQuery toQuery(
      UUID environmentId, UUID processInstanceId, ActorPrincipal actor) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(processInstanceId, "processInstanceId is required");
    Objects.requireNonNull(actor, "actor is required");

    return new GetProcessInstanceSummaryQuery(
        environmentId, processInstanceId, actor.teamScopeIds(), actor.isPlatformAdmin());
  }

  public ProcessInstanceSummaryResponse toResponse(ProcessInstanceSummaryView v) {
    Objects.requireNonNull(v, "view is required");
    return new ProcessInstanceSummaryResponse(
        v.id(), v.status(), v.activeElementsCount(), v.openIncidentsCount(), v.endTime());
  }
}
