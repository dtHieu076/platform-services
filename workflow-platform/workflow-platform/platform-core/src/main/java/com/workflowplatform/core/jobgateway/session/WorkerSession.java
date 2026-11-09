package com.workflowplatform.core.jobgateway.session;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.integration.dto.ServiceContracts.AuthenticatedServiceResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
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
  private final AuthenticatedServiceResponse principal;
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
  private final ConcurrentMap<String, AtomicInteger> inFlightByTopic = new ConcurrentHashMap<>();
  private final ConcurrentMap<Long, String> topicByJobKey = new ConcurrentHashMap<>();

  private final String sdkVersion;
  private final Instant registeredAt;

  public WorkerSession(
      String sessionId,
      String workerId,
      AuthenticatedServiceResponse principal,
      Set<String> grantedTopics,
      int maxJobsActive,
      long jobTimeoutMs,
      WebSocketSession ws,
      ObjectMapper objectMapper,
      String sdkVersion,
      Instant registeredAt) {
    this.sessionId = sessionId;
    this.workerId = workerId;
    this.principal = principal;
    this.grantedTopics = Set.copyOf(grantedTopics);
    this.maxJobsActive = maxJobsActive;
    this.reportedCapacity.set(maxJobsActive);
    this.jobTimeoutMs = jobTimeoutMs;
    this.ws = ws;
    this.objectMapper = objectMapper;
    this.sdkVersion = sdkVersion;
    this.registeredAt = registeredAt;
  }

  // ============================================================
  // Capacity / job accounting
  // ============================================================

  public int requestableSlots() {
    return Math.max(0, reportedCapacity.get() - inFlightJobs.get());
  }

  public void onCapacityReported(int slots) {
    reportedCapacity.set(Math.min(Math.max(0, slots), maxJobsActive));
  }

  public String getSdkVersion() {
    return sdkVersion;
  }

  public Instant getRegisteredAt() {
    return registeredAt;
  }

  public boolean supportsContextPull() {
    return sdkVersion != null && !sdkVersion.isBlank() && compareVersions(sdkVersion, "1.1.0") >= 0;
  }

  /**
   * Atomic check-and-increment để dùng từ stream dispatch. Trả về true nếu session còn chỗ và job
   * đã được "reserve" — caller chịu trách nhiệm gửi message và gọi {@link #onJobFinished(long)} khi
   * job kết thúc.
   *
   * <p>Khác với {@link #onJobDispatched(long)} (không check) — method cũ chỉ dùng khi caller đã
   * chắc chắn còn capacity (pull model).
   */
  public boolean tryAcceptJob(String topic, long jobKey) {
    if (isClosed()) {
      return false;
    }
    while (true) {
      int current = inFlightJobs.get();
      int capacity = reportedCapacity.get();
      if (current >= capacity) {
        return false;
      }
      if (inFlightJobs.compareAndSet(current, current + 1)) {
        activeJobKeys.add(jobKey);
        if (topic != null && !topic.isBlank()) {
          topicByJobKey.put(jobKey, topic);
          inFlightByTopic.computeIfAbsent(topic, k -> new AtomicInteger()).incrementAndGet();
        }
        return true;
      }
    }
  }

  public void onJobDispatched(long jobKey) {
    inFlightJobs.incrementAndGet();
    activeJobKeys.add(jobKey);
  }

  public void onJobFinished(long jobKey) {
    String topic = topicByJobKey.remove(jobKey);
    if (topic != null) {
      AtomicInteger counter = inFlightByTopic.get(topic);
      if (counter != null) {
        counter.decrementAndGet();
      }
    }
    if (activeJobKeys.remove(jobKey)) {
      inFlightJobs.decrementAndGet();
    }
  }

  public Map<String, Integer> inFlightByTopicSnapshot() {
    Map<String, Integer> snapshot = new HashMap<>();
    inFlightByTopic.forEach((topic, counter) -> snapshot.put(topic, counter.get()));
    return Map.copyOf(snapshot);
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

  private static int compareVersions(String v, String min) {
    String[] va = v.split("\\.");
    String[] vb = min.split("\\.");
    int n = Math.max(va.length, vb.length);
    for (int i = 0; i < n; i++) {
      int a = i < va.length ? parseSafe(va[i]) : 0;
      int b = i < vb.length ? parseSafe(vb[i]) : 0;
      if (a != b) return Integer.compare(a, b);
    }
    return 0;
  }

  private static int parseSafe(String s) {
    try {
      return Integer.parseInt(s);
    } catch (NumberFormatException e) {
      return 0;
    }
  }
}
