package com.workflowplatform.core.bpmnevent.service;

import com.workflowplatform.core.bpmnevent.dto.request.BroadcastSignalRequest;
import com.workflowplatform.core.bpmnevent.dto.request.PublishMessageRequest;
import com.workflowplatform.core.bpmnevent.dto.response.BroadcastSignalResponse;
import com.workflowplatform.core.bpmnevent.dto.response.PublishMessageResponse;
import java.util.UUID;

public interface BpmnEventService {

  PublishMessageResponse publishMessage(UUID environmentId, PublishMessageRequest request);

  BroadcastSignalResponse broadcastSignal(UUID environmentId, BroadcastSignalRequest request);
}
