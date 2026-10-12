package com.workflowplatform.core.realtime.session;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

@Slf4j
@Component
public class UiSessionRegistry {

  private final ObjectMapper objectMapper;
  private final ConcurrentMap<String, UiSession> sessions = new ConcurrentHashMap<>();

  public UiSessionRegistry(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  public void register(WebSocketSession ws, ActorPrincipal actor) {
    sessions.put(ws.getId(), new UiSession(ws, actor, objectMapper));
    log.info(
        "ui_ws_registered sessionId={} actorId={} envId={}",
        ws.getId(),
        actor.id(),
        actor.environmentId());
  }

  public void remove(String sessionId) {
    UiSession removed = sessions.remove(sessionId);
    if (removed != null) {
      log.info(
          "ui_ws_removed sessionId={} actorId={} topics={}",
          sessionId,
          removed.actor().id(),
          removed.topics());
    }
  }

  public Optional<UiSession> find(String sessionId) {
    return Optional.ofNullable(sessions.get(sessionId));
  }

  /** Gửi event tới mọi session đã subscribe topic và thuộc đúng environment. */
  public void broadcast(String topic, UUID environmentId, Map<String, Object> payload) {
    for (UiSession s : sessions.values()) {
      if (s.isClosed()) continue;
      if (!s.topics().contains(topic)) continue;
      if (environmentId != null
          && s.actor().environmentId() != null
          && !environmentId.equals(s.actor().environmentId())) continue;
      s.sendEvent(topic, payload);
    }
  }

  /** UiSession — wrapper bọc WebSocketSession, có lock khi send, có danh sách topic. */
  public static final class UiSession {
    private final WebSocketSession ws;
    private final ActorPrincipal actor;
    private final ObjectMapper objectMapper;
    private final Set<String> topics = ConcurrentHashMap.newKeySet();
    private final Object sendLock = new Object();

    UiSession(WebSocketSession ws, ActorPrincipal actor, ObjectMapper om) {
      this.ws = ws;
      this.actor = actor;
      this.objectMapper = om;
    }

    public ActorPrincipal actor() {
      return actor;
    }

    public Set<String> topics() {
      return Set.copyOf(topics);
    }

    public boolean isClosed() {
      return !ws.isOpen();
    }

    public void subscribe(List<String> newTopics) {
      topics.addAll(newTopics);
    }

    public void unsubscribe(List<String> toRemove) {
      topics.removeAll(toRemove);
    }

    public void send(Object message) {
      if (isClosed()) return;
      try {
        String json = objectMapper.writeValueAsString(message);
        synchronized (sendLock) {
          if (ws.isOpen()) ws.sendMessage(new TextMessage(json));
        }
      } catch (IOException e) {
        log.warn("ui_ws_send_failed sessionId={} error={}", ws.getId(), e.getMessage());
      }
    }

    public void sendEvent(String topic, Map<String, Object> payload) {
      send(com.workflowplatform.core.realtime.dto.UiWsMessages.Event.of(topic, payload));
    }
  }
}
