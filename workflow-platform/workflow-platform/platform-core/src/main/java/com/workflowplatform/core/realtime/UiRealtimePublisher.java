package com.workflowplatform.core.realtime;

import com.workflowplatform.core.realtime.integration.WorkerRosterPort;
import com.workflowplatform.core.realtime.session.UiSessionRegistry;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UiRealtimePublisher {

  public static final String TOPIC_WORKER_STATUS = "worker.status";
  public static final String TOPIC_SERVICE_CONNECTION = "service.connection";
  public static final String TOPIC_TIMELINE = "instance.timeline";
  public static final String TOPIC_BACKGROUND_JOB = "background.job";

  private final UiSessionRegistry registry;
  private final WorkerRosterPort workerRoster;

  // ============================================================
  // EXISTING — broadcast tới mọi subscriber
  // ============================================================

  public void publishWorkerStatus(
      UUID environmentId,
      String workerId,
      UUID serviceId,
      String status,
      List<String> topics,
      Instant lastHeartbeat) {

    publishWorkerStatus(
        environmentId, workerId, serviceId, status, topics, lastHeartbeat, null, null, null);
  }

  /**
   * Gửi snapshot trạng thái tất cả worker đang active trong environment tới một session cụ thể.
   * Được gọi ngay sau khi session subscribe topic {@link #TOPIC_WORKER_STATUS} — tránh race khi UI
   * mở muộn.
   */
  public void sendWorkerSnapshotTo(UiSessionRegistry.UiSession session, UUID environmentId) {
    if (session == null || environmentId == null) return;

    var workers = workerRoster.findActiveByEnvironment(environmentId);
    for (var w : workers) {
      session.sendEvent(
          TOPIC_WORKER_STATUS,
          buildWorkerStatusPayload(
              w.workerId(),
              w.serviceId(),
              "online",
              w.grantedTopics(),
              w.lastHeartbeat(),
              null,
              null,
              null));
    }
  }

  public void publishWorkerStatus(
      UUID environmentId,
      String workerId,
      UUID serviceId,
      String status,
      List<String> topics,
      Instant lastHeartbeat,
      Integer inFlight,
      Integer maxJobs,
      Map<String, Integer> inFlightByTopic) {

    registry.broadcast(
        TOPIC_WORKER_STATUS,
        environmentId,
        buildWorkerStatusPayload(
            workerId,
            serviceId,
            status,
            topics,
            lastHeartbeat,
            inFlight,
            maxJobs,
            inFlightByTopic));
  }

  // ============================================================
  // PRIVATE
  // ============================================================
  private Map<String, Object> buildWorkerStatusPayload(
      String workerId,
      UUID serviceId,
      String status,
      List<String> topics,
      Instant lastHeartbeat,
      Integer inFlight,
      Integer maxJobs,
      Map<String, Integer> inFlightByTopic) {

    Instant hb = lastHeartbeat == null ? Instant.now() : lastHeartbeat;

    Map<String, Object> payload = new java.util.HashMap<>();
    payload.put("workerId", workerId);
    payload.put("serviceId", serviceId.toString());
    payload.put("status", status);
    payload.put("topics", topics == null ? List.of() : List.copyOf(topics));
    payload.put("lastHeartbeat", hb.toString());
    payload.put("occurredAt", Instant.now().toString());

    if (inFlight != null) {
      payload.put("inFlight", inFlight);
    }
    if (maxJobs != null) {
      payload.put("maxJobs", maxJobs);
    }
    if (inFlightByTopic != null) {
      payload.put("inFlightByTopic", inFlightByTopic);
    }
    return payload;
  }
}
