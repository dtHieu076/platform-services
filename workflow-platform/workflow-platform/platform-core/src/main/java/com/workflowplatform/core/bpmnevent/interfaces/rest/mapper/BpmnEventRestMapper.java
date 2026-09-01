package com.workflowplatform.core.bpmnevent.interfaces.rest.mapper;

import com.workflowplatform.core.bpmnevent.application.command.BroadcastSignalCommand;
import com.workflowplatform.core.bpmnevent.application.command.PublishMessageCommand;
import com.workflowplatform.core.bpmnevent.application.view.BroadcastSignalView;
import com.workflowplatform.core.bpmnevent.application.view.PublishMessageView;
import com.workflowplatform.core.bpmnevent.interfaces.rest.request.BroadcastSignalRequest;
import com.workflowplatform.core.bpmnevent.interfaces.rest.request.PublishMessageRequest;
import com.workflowplatform.core.bpmnevent.interfaces.rest.response.BroadcastSignalResponse;
import com.workflowplatform.core.bpmnevent.interfaces.rest.response.PublishMessageResponse;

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

    public PublishMessageResponse toResponse(PublishMessageView view) {
        return new PublishMessageResponse(view.messageId(), view.publishedAt());
    }

    public BroadcastSignalResponse toResponse(BroadcastSignalView view) {
        return new BroadcastSignalResponse(view.broadcastedAt());
    }
}
