package com.workflowplatform.core.bpmnevent;

import com.workflowplatform.core.bpmnevent.dto.request.BroadcastSignalRequest;
import com.workflowplatform.core.bpmnevent.dto.request.PublishMessageRequest;
import com.workflowplatform.core.bpmnevent.dto.response.BroadcastSignalResponse;
import com.workflowplatform.core.bpmnevent.dto.response.PublishMessageResponse;
import com.workflowplatform.core.bpmnevent.service.BpmnEventService;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import jakarta.validation.Valid;
import java.util.UUID;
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

  private final BpmnEventService service;
  private final EnvironmentResolver environmentResolver;

  @PostMapping("/messages/publish")
  public ResponseEntity<PublishMessageResponse> publishMessage(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody PublishMessageRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(service.publishMessage(environmentId, request));
  }

  @PostMapping("/signals/broadcast")
  public ResponseEntity<BroadcastSignalResponse> broadcastSignal(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody BroadcastSignalRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(service.broadcastSignal(environmentId, request));
  }
}
