package com.workflowplatform.core.processinstance.infrastructure.persistence.mapper;

import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import com.workflowplatform.core.processinstance.application.view.TimelineEventView;
import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceTimelineEventJpaEntity;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessInstanceTimelineEventJpaMapper {

  public ProcessInstanceTimelineEventJpaEntity toEntity(AppendTimelineEventCommand c) {
    ProcessInstanceTimelineEventJpaEntity e = new ProcessInstanceTimelineEventJpaEntity();
    e.setId(UUID.randomUUID());
    e.setProcessInstanceId(c.processInstanceId());
    e.setEnvironmentId(c.environmentId());
    e.setOccurredAt(c.occurredAt());
    e.setZeebePosition(c.zeebePosition());
    e.setEventType(c.eventType().name());
    e.setSource(c.source().name());
    e.setActorType(c.actorType());
    e.setActorId(c.actorId());
    e.setWorkerInstanceId(c.workerInstanceId());
    e.setWorkerServiceId(c.workerServiceId());
    e.setWorkerServiceName(c.workerServiceName());
    e.setElementId(c.elementId());
    e.setElementName(c.elementName());
    e.setElementInstanceKey(c.elementInstanceKey());
    e.setJobKey(c.jobKey());
    e.setTopicName(c.topicName());
    e.setVariablesReceived(c.variablesReceived());
    e.setVariablesEmitted(c.variablesEmitted());
    e.setErrorCode(c.errorCode());
    e.setErrorMessage(c.errorMessage());
    e.setDurationMs(c.durationMs());
    e.setCorrelationId(c.correlationId());
    e.setRequestId(c.requestId());
    e.setMetadata(c.metadata());
    return e;
  }

  public TimelineEventView toView(ProcessInstanceTimelineEventJpaEntity e) {
    return new TimelineEventView(
        e.getId(),
        e.getOccurredAt(),
        e.getEventType(),
        e.getSource(),
        e.getActorType(),
        e.getActorId(),
        e.getWorkerInstanceId(),
        e.getWorkerServiceId(),
        e.getWorkerServiceName(),
        e.getElementId(),
        e.getElementName(),
        e.getElementInstanceKey(),
        e.getJobKey(),
        e.getTopicName(),
        e.getVariablesReceived(),
        e.getVariablesEmitted(),
        e.getErrorCode(),
        e.getErrorMessage(),
        e.getDurationMs(),
        e.getCorrelationId(),
        e.getRequestId(),
        e.getMetadata());
  }
}
