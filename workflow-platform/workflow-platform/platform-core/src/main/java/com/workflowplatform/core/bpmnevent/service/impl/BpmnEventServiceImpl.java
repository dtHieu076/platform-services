package com.workflowplatform.core.bpmnevent.service.impl;

import com.workflowplatform.core.bpmnevent.dto.request.BroadcastSignalRequest;
import com.workflowplatform.core.bpmnevent.dto.request.PublishMessageRequest;
import com.workflowplatform.core.bpmnevent.dto.response.BroadcastSignalResponse;
import com.workflowplatform.core.bpmnevent.dto.response.PublishMessageResponse;
import com.workflowplatform.core.bpmnevent.integration.BpmnEventAuditPort;
import com.workflowplatform.core.bpmnevent.mapper.BpmnEventMapper;
import com.workflowplatform.core.bpmnevent.policy.BpmnMessagePublishPolicy;
import com.workflowplatform.core.bpmnevent.policy.BpmnSignalBroadcastPolicy;
import com.workflowplatform.core.bpmnevent.service.BpmnEventService;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.workflowengine.command.BroadcastWorkflowSignalCommand;
import com.workflowplatform.core.shared.workflowengine.command.PublishWorkflowMessageCommand;
import com.workflowplatform.core.shared.workflowengine.port.WorkflowMessagePort;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BpmnEventServiceImpl implements BpmnEventService {

  private final WorkflowMessagePort workflowMessages;
  private final BpmnEventAuditPort audit;
  private final ClockPort clock;
  private final BpmnMessagePublishPolicy publishPolicy;
  private final BpmnSignalBroadcastPolicy broadcastPolicy;

  // ============================================================
  // 1. PUBLISH MESSAGE
  // ============================================================

  @Override
  public PublishMessageResponse publishMessage(UUID environmentId, PublishMessageRequest request) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request");

    publishPolicy.validate(request.name(), request.correlationKey());

    var result =
        workflowMessages.publish(
            new PublishWorkflowMessageCommand(
                request.name(),
                request.correlationKey(),
                request.messageId(),
                request.variables(),
                request.timeToLive()));

    Map<String, Object> details = new LinkedHashMap<>();
    if (result.messageId() != null) {
      details.put("messageId", result.messageId());
    }
    audit.record(environmentId, "MESSAGE_PUBLISHED", "BPMN_MESSAGE", request.name(), details);

    return BpmnEventMapper.toPublishResponse(result.messageId(), clock.now());
  }

  // ============================================================
  // 2. BROADCAST SIGNAL
  // ============================================================

  @Override
  public BroadcastSignalResponse broadcastSignal(
      UUID environmentId, BroadcastSignalRequest request) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request");

    broadcastPolicy.validate(request.name());

    workflowMessages.broadcast(
        new BroadcastWorkflowSignalCommand(request.name(), request.variables()));

    audit.record(environmentId, "SIGNAL_BROADCASTED", "BPMN_SIGNAL", request.name(), Map.of());

    Instant now = clock.now();
    return BpmnEventMapper.toBroadcastResponse(now);
  }
}
