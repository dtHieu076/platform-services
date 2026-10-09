package com.workflowplatform.core.processinstance.interfaces.rest.mapper;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceDetailQuery;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ProcessInstanceDetailRestMapper {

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
}
