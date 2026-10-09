package com.workflowplatform.core.bpmnevent.interfaces.rest;

import com.workflowplatform.core.bpmnevent.application.port.in.BroadcastSignalUseCase;
import com.workflowplatform.core.bpmnevent.application.port.in.PublishMessageUseCase;
import com.workflowplatform.core.bpmnevent.interfaces.rest.mapper.BpmnEventRestMapper;
import com.workflowplatform.core.bpmnevent.interfaces.rest.request.BroadcastSignalRequest;
import com.workflowplatform.core.bpmnevent.interfaces.rest.request.PublishMessageRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class BpmnEventController {

  private final PublishMessageUseCase publishMessage;
  private final BroadcastSignalUseCase broadcastSignal;
  private final BpmnEventRestMapper mapper;

  @PostMapping("/messages/publish")
  public ResponseEntity<?> publishMessage(
      @RequestHeader("X-Environment") String environment,
      @RequestBody PublishMessageRequest request) {
    return ResponseEntity.ok(publishMessage.execute(mapper.toCommand(environment, request)));
  }

  @PostMapping("/signals/broadcast")
  public ResponseEntity<?> broadcastSignal(
      @RequestHeader("X-Environment") String environment,
      @RequestBody BroadcastSignalRequest request) {
    return ResponseEntity.ok(broadcastSignal.execute(mapper.toCommand(environment, request)));
  }
}
