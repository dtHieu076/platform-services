package com.workflowplatform.core.processinstance.interfaces.rest.mapper;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceTimelineQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceTimelineView;
import com.workflowplatform.core.processinstance.application.view.TimelineEventView;
import com.workflowplatform.core.processinstance.interfaces.rest.response.ProcessInstanceTimelineResponse;
import com.workflowplatform.core.processinstance.interfaces.rest.response.TimelineEventResponse;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class ProcessInstanceTimelineRestMapper {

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

  public ProcessInstanceTimelineResponse toResponse(ProcessInstanceTimelineView v) {
    return new ProcessInstanceTimelineResponse(
        v.instanceId(),
        v.items().stream().map(this::toResponse).toList(),
        v.totalItems(),
        v.page(),
        v.pageSize());
  }

  public TimelineEventResponse toResponse(TimelineEventView v) {
    return new TimelineEventResponse(
        v.id(),
        v.occurredAt(),
        v.eventType(),
        v.source(),
        v.actorType(),
        v.actorId(),
        v.workerInstanceId(),
        v.workerServiceId(),
        v.workerServiceName(),
        v.elementId(),
        v.elementName(),
        v.elementInstanceKey(),
        v.jobKey(),
        v.topicName(),
        v.variablesReceived(),
        v.variablesEmitted(),
        v.errorCode(),
        v.errorMessage(),
        v.durationMs(),
        v.correlationId(),
        v.requestId(),
        v.metadata());
  }
}
