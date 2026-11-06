package com.workflowplatform.core.jobgateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.jobgateway.dto.WsMessages;
import com.workflowplatform.core.jobgateway.service.JobGatewayCommandService;
import com.workflowplatform.core.jobgateway.service.WorkerSessionService;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Slf4j
@Component
@RequiredArgsConstructor
public class WorkerWebSocketHandler extends TextWebSocketHandler {

  private final WorkerSessionService sessionService;
  private final JobGatewayCommandService jobCommandService;
  private final ObjectMapper objectMapper;

  // ============================================================
  // LIFECYCLE
  // ============================================================

  @Override
  public void afterConnectionEstablished(WebSocketSession session) {
    log.info("ws_connection_established sessionId={}", session.getId());
  }

  @Override
  public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    sessionService.onSessionClosed(session.getId());
    log.info(
        "ws_connection_closed sessionId={} code={} reason={}",
        session.getId(),
        status.getCode(),
        status.getReason());
  }

  @Override
  public void handleTransportError(WebSocketSession session, Throwable exception) {
    log.warn("ws_transport_error sessionId={} error={}", session.getId(), exception.getMessage());
    sessionService.onSessionClosed(session.getId());
  }

  // ============================================================
  // MESSAGE DISPATCH
  // ============================================================

  @Override
  protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
    WsMessages.Incoming incoming;
    try {
      incoming = objectMapper.readValue(message.getPayload(), WsMessages.Incoming.class);
    } catch (Exception e) {
      log.warn("ws_bad_message sessionId={} error={}", session.getId(), e.getMessage());
      session.close(new CloseStatus(4400, "bad-message"));
      return;
    }

    switch (incoming) {
      case WsMessages.Register r -> handleRegister(session, r);
      case WsMessages.Capacity c -> sessionService.onCapacity(session.getId(), c.availableSlots());
      case WsMessages.Heartbeat h -> sessionService.onHeartbeat(session.getId(), h.activeJobKeys());
      case WsMessages.Complete c ->
          jobCommandService.complete(session.getId(), c.jobKey(), c.variables());
      case WsMessages.Fail f ->
          jobCommandService.fail(
              session.getId(), f.jobKey(), f.errorMessage(), f.errorDetails(), f.retryBackoffMs());
      case WsMessages.BpmnError e ->
          jobCommandService.throwBpmnError(
              session.getId(), e.jobKey(), e.errorCode(), e.errorMessage(), e.variables());
      case WsMessages.Deregister d -> {
        log.info("ws_deregister sessionId={} reason={}", session.getId(), d.reason());
        session.close(new CloseStatus(1000, "deregister"));
      }
      case WsMessages.ContextPullResponse r -> sessionService.onContextPullResponse(r);
      case WsMessages.Pong p -> {
        /* alive */
      }
    }
  }

  // ============================================================
  // REGISTER
  // ============================================================

  private void handleRegister(WebSocketSession session, WsMessages.Register request) {
    WorkerSessionService.RegisterOutcome outcome = sessionService.register(session, request);

    if (!outcome.success()) {
      sendSafe(session, WsMessages.ReRegisterRequired.of(outcome.failureReason()));
      closeQuietly(session, outcome.closeCode(), outcome.failureReason());
      return;
    }

    outcome
        .session()
        .send(
            WsMessages.Registered.of(
                session.getId(), outcome.grantedTopics(), outcome.rejectedTopics()));
  }

  // ============================================================
  // WEBSOCKET HELPERS
  // ============================================================

  private void sendSafe(WebSocketSession session, Object message) {
    try {
      session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
    } catch (IOException e) {
      log.warn("ws_send_failed sessionId={} error={}", session.getId(), e.getMessage());
    }
  }

  private void closeQuietly(WebSocketSession session, int code, String reason) {
    try {
      session.close(new CloseStatus(code, reason));
    } catch (Exception ignored) {
      // session đã đóng
    }
  }
}
