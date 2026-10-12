package com.workflowplatform.core.realtime;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.realtime.dto.UiWsMessages;
import com.workflowplatform.core.realtime.interceptor.UiHandshakeInterceptor;
import com.workflowplatform.core.realtime.session.UiSessionRegistry;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.UUID;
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
public class UiWebSocketHandler extends TextWebSocketHandler {

  private final UiSessionRegistry registry;
  private final UiRealtimePublisher realtime;
  private final ObjectMapper objectMapper;

  @Override
  public void afterConnectionEstablished(WebSocketSession session) {
    ActorPrincipal actor =
        (ActorPrincipal) session.getAttributes().get(UiHandshakeInterceptor.ATTR_PRINCIPAL);
    registry.register(session, actor);
  }

  @Override
  public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    registry.remove(session.getId());
  }

  @Override
  public void handleTransportError(WebSocketSession session, Throwable ex) {
    log.warn("ui_ws_transport_error sessionId={} error={}", session.getId(), ex.getMessage());
    registry.remove(session.getId());
  }

  @Override
  protected void handleTextMessage(WebSocketSession session, TextMessage msg) throws Exception {
    UiWsMessages.Incoming incoming;
    try {
      incoming = objectMapper.readValue(msg.getPayload(), UiWsMessages.Incoming.class);
    } catch (Exception e) {
      session.close(new CloseStatus(4400, "bad-message"));
      return;
    }

    registry
        .find(session.getId())
        .ifPresent(
            s -> {
              switch (incoming) {
                case UiWsMessages.Subscribe sub -> {
                  s.subscribe(sub.topics());
                  s.send(UiWsMessages.Subscribed.of(sub.topics()));

                  // gửi snapshot nếu subscribe worker.status
                  if (sub.topics().contains(UiRealtimePublisher.TOPIC_WORKER_STATUS)) {
                    UUID envId = s.actor().environmentId();
                    if (envId != null) {
                      realtime.sendWorkerSnapshotTo(s, envId);
                    }
                  }
                }
                case UiWsMessages.Unsubscribe unsub -> s.unsubscribe(unsub.topics());
                case UiWsMessages.Ping p -> s.send(UiWsMessages.Pong.of());
              }
            });
  }
}
