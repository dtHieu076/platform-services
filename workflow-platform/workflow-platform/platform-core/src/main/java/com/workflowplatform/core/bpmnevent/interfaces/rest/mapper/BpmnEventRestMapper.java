package com.workflowplatform.core.bpmnevent.interfaces.rest.mapper;

import com.workflowplatform.core.bpmnevent.application.command.BroadcastSignalCommand;
import com.workflowplatform.core.bpmnevent.application.command.PublishMessageCommand;
import com.workflowplatform.core.bpmnevent.interfaces.rest.request.BroadcastSignalRequest;
import com.workflowplatform.core.bpmnevent.interfaces.rest.request.PublishMessageRequest;
import org.springframework.stereotype.Component;

@Component
public final class BpmnEventRestMapper {

  public PublishMessageCommand toCommand(String environment, PublishMessageRequest request) {
    return new PublishMessageCommand(
        environment,
        request.name(),
        request.correlationKey(),
        request.messageId(),
        request.timeToLive(),
        request.variables());
  }

  public BroadcastSignalCommand toCommand(String environment, BroadcastSignalRequest request) {
    return new BroadcastSignalCommand(environment, request.name(), request.variables());
  }
}
