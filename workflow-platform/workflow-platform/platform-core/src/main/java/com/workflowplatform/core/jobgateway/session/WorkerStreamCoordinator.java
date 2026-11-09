package com.workflowplatform.core.jobgateway.session;

import com.workflowplatform.core.integration.dto.ServiceContracts.AuthenticatedServiceResponse;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.RetryBackoff;
import com.workflowplatform.core.jobgateway.integration.JobCommandPort;
import com.workflowplatform.core.jobgateway.integration.WorkerLifecyclePort;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Facade điều phối giữa SDK WebSocket session và Zeebe stream. class này chỉ làm 3 việc:
 *
 * <ul>
 *   <li>Khi session báo capacity → đảm bảo stream cho các topic đã được mở.
 *   <li>Khi session heartbeat → chỉ cập nhật trạng thái; stream tự push job, không cần poke.
 *   <li>Khi session đóng → release in-flight job + dọn stream nếu không còn ai dùng topic.
 * </ul>
 */
@Slf4j
@Component
public class WorkerStreamCoordinator {

  private final WorkerSessionRegistry registry;
  private final StreamLifecycleManager streamLifecycle;
  private final JobCommandPort jobs;
  private final WorkerLifecyclePort workerLifecycle;
  private final UiRealtimePublisher realtime;
  private final WorkerMetricsThrottle metricsThrottle;
  private final ScheduledExecutorService cleanupScheduler;

  public WorkerStreamCoordinator(
      WorkerSessionRegistry registry,
      StreamLifecycleManager streamLifecycle,
      JobCommandPort jobs,
      WorkerLifecyclePort workerLifecycle,
      UiRealtimePublisher realtime,
      WorkerMetricsThrottle metricsThrottle) {
    this.registry = registry;
    this.streamLifecycle = streamLifecycle;
    this.jobs = jobs;
    this.workerLifecycle = workerLifecycle;
    this.realtime = realtime;
    this.metricsThrottle = metricsThrottle;
    this.cleanupScheduler =
        Executors.newSingleThreadScheduledExecutor(
            r -> {
              Thread t = new Thread(r, "job-dispatch-map-cleanup");
              t.setDaemon(true);
              return t;
            });
  }

  // ============================================================
  // Entry points — gọi từ WorkerSessionServiceImpl
  // ============================================================

  /** Đảm bảo mỗi topic trong {@code topics} có stream đang mở (idempotent). */
  public void ensureStreamsFor(Collection<String> topics) {
    streamLifecycle.ensureStreamsFor(topics);
  }

  public void onCapacity(String sessionId, int slots) {
    Optional<WorkerSession> session = registry.find(sessionId);
    if (session.isEmpty()) {
      return;
    }
    WorkerSession s = session.get();
    s.onCapacityReported(slots);

    // Lazy open stream cho các topic của session (idempotent)
    streamLifecycle.ensureStreamsFor(s.getGrantedTopics());

    // SDK vừa tăng slot → kéo job từ queue xuống
    for (String topic : s.getGrantedTopics()) {
      streamLifecycle.drainPendingQueue(topic);
    }
  }

  public void onHeartbeat(String sessionId, List<Long> activeJobKeys) {
    registry
        .find(sessionId)
        .ifPresent(
            s -> {
              s.onHeartbeat();
              Instant now = Instant.now();
              try {
                AuthenticatedServiceResponse principal = s.getPrincipal();
                workerLifecycle.heartbeat(
                    s.getWorkerId(),
                    principal.serviceId(),
                    principal.environmentId(),
                    Map.of("activeJobKeys", activeJobKeys),
                    now);

                realtime.publishWorkerStatus(
                    principal.environmentId(),
                    s.getWorkerId(),
                    principal.serviceId(),
                    "online",
                    new ArrayList<>(s.getGrantedTopics()),
                    now,
                    s.getInFlightJobs().get(),
                    s.getMaxJobsActive(),
                    s.inFlightByTopicSnapshot());
              } catch (RuntimeException ex) {
                log.warn(
                    "ws_heartbeat_persist_failed sessionId={} workerId={} error={}",
                    sessionId,
                    s.getWorkerId(),
                    ex.getMessage());
              }

              streamLifecycle.ensureStreamsFor(s.getGrantedTopics());
              // Không drain ở đây — heartbeat không thay đổi capacity.
              // Drain đã được trigger bởi onJobFinished và onCapacity.
            });
  }

  public void onJobFinished(String sessionId, long jobKey) {
    registry
        .find(sessionId)
        .ifPresent(
            s -> {
              s.onJobFinished(jobKey);

              // Trigger drain cho mọi topic của session — job trong queue sẽ được dispatch
              for (String topic : s.getGrantedTopics()) {
                streamLifecycle.drainPendingQueue(topic);
              }

              if (metricsThrottle.tryAcquire(s.getWorkerId())) {
                var p = s.getPrincipal();
                realtime.publishWorkerStatus(
                    p.environmentId(),
                    s.getWorkerId(),
                    p.serviceId(),
                    "online",
                    new ArrayList<>(s.getGrantedTopics()),
                    Instant.now(),
                    s.getInFlightJobs().get(),
                    s.getMaxJobsActive(),
                    s.inFlightByTopicSnapshot());
              }
            });

    cleanupScheduler.schedule(() -> registry.forgetJob(jobKey), 30, TimeUnit.SECONDS);
  }

  public void onSessionClosed(WorkerSession session) {
    if (session == null) return;

    try {
      registry.failPendingPulls(session.getWorkerId(), "SESSION_CLOSED");
    } catch (RuntimeException ex) {
      log.warn(
          "fail_pending_pulls_failed workerId={} error={}", session.getWorkerId(), ex.getMessage());
    }

    // 1. Release in-flight jobs (giữ nguyên)
    for (Long jobKey : session.activeJobKeys()) {
      try {
        jobs.fail(
            JobKey.of(jobKey),
            "Worker disconnected",
            "Session closed unexpectedly",
            RetryBackoff.of(null));
      } catch (RuntimeException ex) {
        log.warn("release_inflight_failed jobKey={} error={}", jobKey, ex.getMessage());
      }
    }

    // 2. FIX: SOFT disconnect thay vì hard unregister.
    //    - Dashboard thấy offline NGAY (findActiveWorkers filter disconnectedAt)
    //    - Zeebe export vẫn lookup được (findActiveById không filter)
    //    - TTL tự dọn entry sau 5m (đã bump ở application.yml)
    try {
      workerLifecycle.markDisconnected(session.getWorkerId(), Instant.now());
      log.info(
          "worker_session_marked_disconnected workerId={} inFlight={}",
          session.getWorkerId(),
          session.getInFlightJobs().get());
    } catch (RuntimeException ex) {
      log.warn(
          "worker_mark_disconnected_failed workerId={} error={}",
          session.getWorkerId(),
          ex.getMessage());
    }

    // 3. Dọn stream (giữ nguyên)
    streamLifecycle.onSessionClosed(session);

    // 4. Broadcast UI offline (giữ nguyên) — đây là kênh realtime chính
    try {
      var p = session.getPrincipal();
      realtime.publishWorkerStatus(
          p.environmentId(),
          session.getWorkerId(),
          p.serviceId(),
          "offline",
          new ArrayList<>(session.getGrantedTopics()),
          Instant.now());
    } catch (RuntimeException ex) {
      log.warn("ui_broadcast_offline_failed error={}", ex.getMessage());
    }
  }
}
