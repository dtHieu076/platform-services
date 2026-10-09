package com.workflowplatform.core.processinstance.interfaces.rest.mapper;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceTimelineQuery;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ProcessInstanceTimelineRestMapper {

  public GetProcessInstanceTimelineQuery toQuery(
      UUID environmentId,
      UUID processInstanceId,
      Instant from,
      Instant to,
      List<String> eventTypes,
      int page,
      int pageSize,
      ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(processInstanceId, "processInstanceId");
    Objects.requireNonNull(actor, "actor");

    Set<String> typeSet = eventTypes == null ? Set.of() : Set.copyOf(eventTypes);

    return new GetProcessInstanceTimelineQuery(
        environmentId,
        processInstanceId,
        from,
        to,
        typeSet,
        page,
        pageSize,
        actor.teamScopeIds(),
        actor.isPlatformAdmin());
  }
}
