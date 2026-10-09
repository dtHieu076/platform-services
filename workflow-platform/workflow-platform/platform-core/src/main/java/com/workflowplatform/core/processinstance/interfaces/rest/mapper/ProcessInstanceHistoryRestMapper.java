package com.workflowplatform.core.processinstance.interfaces.rest.mapper;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceHistoryQuery;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ProcessInstanceHistoryRestMapper {

  public GetProcessInstanceHistoryQuery toQuery(
      UUID environmentId, UUID processInstanceId, ActorPrincipal actor) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(processInstanceId, "processInstanceId is required");
    Objects.requireNonNull(actor, "actor is required");

    return new GetProcessInstanceHistoryQuery(
        environmentId, processInstanceId, actor.teamScopeIds(), actor.isPlatformAdmin());
  }
}
