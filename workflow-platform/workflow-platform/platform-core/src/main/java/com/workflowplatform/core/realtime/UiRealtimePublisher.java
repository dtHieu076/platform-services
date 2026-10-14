package com.workflowplatform.core.realtime;

import com.workflowplatform.core.realtime.integration.WorkerRosterPort;
import com.workflowplatform.core.realtime.session.UiSessionRegistry;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UiRealtimePublisher {

  public static final String TOPIC_WORKER_STATUS = "worker.status";
  public static final String TOPIC_INSTANCE_STATUS = "instance.status";
  public static final String TOPIC_SERVICE_CONNECTION = "service.connection";
  public static final String TOPIC_TIMELINE = "instance.timeline";
  public static final String TOPIC_BACKGROUND_JOB = "background.job";

  public static final String TOPIC_INSTANCE_ELEMENT_ACTIVATED = "instance.element.activated";
  public static final String TOPIC_INSTANCE_ELEMENT_COMPLETED = "instance.element.completed";
  public static final String TOPIC_INSTANCE_JOB_COMPLETED = "instance.job.completed";
  public static final String TOPIC_INSTANCE_INCIDENT_OPENED = "instance.incident.opened";
  public static final String TOPIC_INSTANCE_VARIABLE_UPDATED = "instance.variable.updated";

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

  public void publishInstanceStatus(
      UUID environmentId,
      UUID instanceId,
      String status,
      Integer openIncidentCount,
      Instant endTime) {

    if (environmentId == null || instanceId == null || status == null) {
      return;
    }

    Map<String, Object> payload = new java.util.HashMap<>();
    payload.put("instanceId", instanceId.toString());
    payload.put("status", status);
    if (openIncidentCount != null) {
      payload.put("openIncidentCount", openIncidentCount);
    }
    if (endTime != null) {
      payload.put("endTime", endTime.toString());
    }
    payload.put("occurredAt", Instant.now().toString());

    registry.broadcast(TOPIC_INSTANCE_STATUS, environmentId, payload);
  }

  // ==== THÊM ==== — Element-level realtime methods

  /**
   * Node vừa được activate (token vừa đi vào element). FE dùng để pulse node + cập nhật hero
   * progress.
   */
  public void publishElementActivated(
      UUID environmentId,
      UUID instanceId,
      String elementId,
      String elementName,
      String elementType,
      Long elementInstanceKey,
      Instant occurredAt) {

    if (environmentId == null || instanceId == null || elementId == null) {
      return;
    }

    Map<String, Object> payload = new HashMap<>();
    payload.put("instanceId", instanceId.toString());
    payload.put("elementId", elementId);
    if (elementName != null) payload.put("elementName", elementName);
    if (elementType != null) payload.put("elementType", elementType);
    if (elementInstanceKey != null) payload.put("elementInstanceKey", elementInstanceKey);
    payload.put("activatedAt", (occurredAt == null ? Instant.now() : occurredAt).toString());
    payload.put("occurredAt", Instant.now().toString());

    registry.broadcast(TOPIC_INSTANCE_ELEMENT_ACTIVATED, environmentId, payload);
  }

  /**
   * Node vừa completed hoặc terminated. FE dùng để flash xanh / đỏ + chuyển node state.
   *
   * @param state "completed" hoặc "terminated"
   */
  public void publishElementCompleted(
      UUID environmentId,
      UUID instanceId,
      String elementId,
      String elementName,
      String elementType,
      Long elementInstanceKey,
      String state,
      Instant occurredAt) {

    if (environmentId == null || instanceId == null || elementId == null) {
      return;
    }

    Map<String, Object> payload = new HashMap<>();
    payload.put("instanceId", instanceId.toString());
    payload.put("elementId", elementId);
    if (elementName != null) payload.put("elementName", elementName);
    if (elementType != null) payload.put("elementType", elementType);
    if (elementInstanceKey != null) payload.put("elementInstanceKey", elementInstanceKey);
    payload.put("state", state == null ? "completed" : state);
    payload.put("completedAt", (occurredAt == null ? Instant.now() : occurredAt).toString());
    payload.put("occurredAt", Instant.now().toString());

    registry.broadcast(TOPIC_INSTANCE_ELEMENT_COMPLETED, environmentId, payload);
  }

  /**
   * Job vừa completed hoặc failed. FE dùng để hiển thị duration, worker, error trong Story / Node
   * Inspector.
   */
  public void publishJobCompleted(
      UUID environmentId,
      UUID instanceId,
      Long jobKey,
      String elementId,
      Long elementInstanceKey,
      String topicName,
      String workerInstanceId,
      UUID workerServiceId,
      String workerServiceName,
      boolean success,
      String errorMessage,
      Integer durationMs,
      Instant occurredAt) {

    if (environmentId == null || instanceId == null) {
      return;
    }

    Map<String, Object> payload = new HashMap<>();
    payload.put("instanceId", instanceId.toString());
    if (jobKey != null) payload.put("jobKey", jobKey);
    if (elementId != null) payload.put("elementId", elementId);
    if (elementInstanceKey != null) payload.put("elementInstanceKey", elementInstanceKey);
    if (topicName != null) payload.put("topicName", topicName);
    if (workerInstanceId != null) payload.put("workerInstanceId", workerInstanceId);
    if (workerServiceId != null) payload.put("workerServiceId", workerServiceId.toString());
    if (workerServiceName != null) payload.put("workerServiceName", workerServiceName);
    payload.put("success", success);
    if (errorMessage != null) payload.put("errorMessage", errorMessage);
    if (durationMs != null) payload.put("durationMs", durationMs);
    payload.put("occurredAt", (occurredAt == null ? Instant.now() : occurredAt).toString());

    registry.broadcast(TOPIC_INSTANCE_JOB_COMPLETED, environmentId, payload);
  }

  /** Incident vừa được tạo. FE dùng để mark node đỏ + hiển thị badge + đẩy vào tab "Vấn đề". */
  public void publishIncidentOpened(
      UUID environmentId,
      UUID instanceId,
      UUID incidentId,
      String incidentType,
      String elementId,
      Long elementInstanceKey,
      String message,
      Instant occurredAt) {

    if (environmentId == null || instanceId == null || incidentId == null) {
      return;
    }

    Map<String, Object> payload = new HashMap<>();
    payload.put("instanceId", instanceId.toString());
    payload.put("incidentId", incidentId.toString());
    if (incidentType != null) payload.put("incidentType", incidentType);
    if (elementId != null) payload.put("elementId", elementId);
    if (elementInstanceKey != null) payload.put("elementInstanceKey", elementInstanceKey);
    if (message != null) payload.put("message", message);
    payload.put("occurredAt", (occurredAt == null ? Instant.now() : occurredAt).toString());

    registry.broadcast(TOPIC_INSTANCE_INCIDENT_OPENED, environmentId, payload);
  }

  /** Variable vừa được cập nhật (từ Zeebe export). FE dùng để cập nhật tab "Dữ liệu" realtime. */
  public void publishVariableUpdated(
      UUID environmentId,
      UUID instanceId,
      String variableName,
      Object newValue,
      Long scopeElementInstanceKey,
      Instant occurredAt) {

    if (environmentId == null || instanceId == null || variableName == null) {
      return;
    }

    Map<String, Object> payload = new HashMap<>();
    payload.put("instanceId", instanceId.toString());
    payload.put("variableName", variableName);
    payload.put("newValue", newValue);
    if (scopeElementInstanceKey != null) {
      payload.put("scopeElementInstanceKey", scopeElementInstanceKey);
    }
    payload.put("occurredAt", (occurredAt == null ? Instant.now() : occurredAt).toString());

    registry.broadcast(TOPIC_INSTANCE_VARIABLE_UPDATED, environmentId, payload);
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
