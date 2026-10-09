package com.workflowplatform.core.jobgateway.application.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.integration.application.result.AuthenticatedService;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

@Slf4j
@Getter
public final class WorkerSession {

  private final String sessionId;
  private final String workerId;
  private final AuthenticatedService principal;
  private final Set<String> grantedTopics;
  private final int maxJobsActive;
  private final long jobTimeoutMs;
  private final WebSocketSession ws;
  private final ObjectMapper objectMapper;

  private final AtomicInteger reportedCapacity = new AtomicInteger(0);
  private final AtomicInteger inFlightJobs = new AtomicInteger(0);
  private final Set<Long> activeJobKeys = ConcurrentHashMap.newKeySet();
  private final AtomicLong lastHeartbeatAt = new AtomicLong(0L);
  private final AtomicBoolean closed = new AtomicBoolean(false);
  private final Object sendLock = new Object();

  public WorkerSession(
      String sessionId,
      String workerId,
      AuthenticatedService principal,
      Set<String> grantedTopics,
      int maxJobsActive,
      long jobTimeoutMs,
      WebSocketSession ws,
      ObjectMapper objectMapper) {
    this.sessionId = sessionId;
    this.workerId = workerId;
    this.principal = principal;
    this.grantedTopics = Set.copyOf(grantedTopics);
    this.maxJobsActive = maxJobsActive;
    this.jobTimeoutMs = jobTimeoutMs;
    this.ws = ws;
    this.objectMapper = objectMapper;
  }

  public int requestableSlots() {
    return Math.max(0, reportedCapacity.get() - inFlightJobs.get());
  }

  public void onCapacityReported(int slots) {
    reportedCapacity.set(Math.min(Math.max(0, slots), maxJobsActive));
  }

  public void onJobDispatched(long jobKey) {
    inFlightJobs.incrementAndGet();
    activeJobKeys.add(jobKey);
  }

  public void onJobFinished(long jobKey) {
    inFlightJobs.decrementAndGet();
    activeJobKeys.remove(jobKey);
  }

  public void onHeartbeat() {
    lastHeartbeatAt.set(System.currentTimeMillis());
  }

  public Set<Long> activeJobKeys() {
    return Set.copyOf(activeJobKeys);
  }

  public boolean isClosed() {
    return closed.get() || !ws.isOpen();
  }

  public void send(Object message) {
    if (isClosed()) return;
    try {
      String json = objectMapper.writeValueAsString(message);
      synchronized (sendLock) {
        if (ws.isOpen()) ws.sendMessage(new TextMessage(json));
      }
    } catch (IOException e) {
      log.warn(
          "ws_send_failed sessionId={} workerId={} error={}", sessionId, workerId, e.getMessage());
    }
  }

  public void close(String reason) {
    if (closed.compareAndSet(false, true)) {
      try {
        ws.close(new CloseStatus(1000, reason));
      } catch (IOException ignored) {
        // session đã đóng
      }
    }
  }
}
