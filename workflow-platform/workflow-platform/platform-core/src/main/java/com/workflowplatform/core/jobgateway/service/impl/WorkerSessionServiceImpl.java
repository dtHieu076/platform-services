package com.workflowplatform.core.jobgateway.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.integration.dto.response.AuthenticatedServiceResponse;
import com.workflowplatform.core.jobgateway.ApiKeyHandshakeInterceptor;
import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;
import com.workflowplatform.core.jobgateway.domain.model.WorkerRegistration;
import com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.ServiceId;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import com.workflowplatform.core.jobgateway.domain.valueobject.WorkerId;
import com.workflowplatform.core.jobgateway.dto.WsMessages;
import com.workflowplatform.core.jobgateway.integration.ServiceWorkerAuthorizationPort;
import com.workflowplatform.core.jobgateway.integration.WorkerLifecyclePort;
import com.workflowplatform.core.jobgateway.service.WorkerSessionService;
import com.workflowplatform.core.jobgateway.session.WorkerSession;
import com.workflowplatform.core.jobgateway.session.WorkerSessionRegistry;
import com.workflowplatform.core.jobgateway.session.WorkerStreamCoordinator;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.WebSocketSession;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkerSessionServiceImpl implements WorkerSessionService {

  private static final int DEFAULT_MAX_JOBS = 50;
  private static final long DEFAULT_JOB_TIMEOUT_MS = 300_000L;

  private final WorkerSessionRegistry registry;
  private final WorkerStreamCoordinator coordinator;
  private final ServiceWorkerAuthorizationPort authorization;
  private final WorkerLifecyclePort workerLifecycle;
  private final ObjectMapper objectMapper;
  private final UiRealtimePublisher realtime;

  // ============================================================
  // REGISTER
  // ============================================================

  @Override
  public RegisterOutcome register(WebSocketSession ws, WsMessages.Register r) {
    AuthenticatedServiceResponse authenticated = principalOf(ws);
    if (authenticated == null) {
      return RegisterOutcome.failure("unauthenticated", 4401);
    }
    if (r.workerId() == null || r.workerId().isBlank()) {
      return RegisterOutcome.failure("missing-worker-id", 4400);
    }
    if (r.topics() == null || r.topics().isEmpty()) {
      return RegisterOutcome.failure("missing-topics", 4400);
    }

    ServicePrincipal servicePrincipal = toServicePrincipal(authenticated);

    List<TopicName> requested = r.topics().stream().map(TopicName::of).toList();
    List<WorkerTopicGrant> grants = authorization.evaluateTopicGrants(servicePrincipal, requested);

    Set<String> granted = new HashSet<>();
    List<WsMessages.RejectedTopic> rejected = new ArrayList<>();
    for (WorkerTopicGrant g : grants) {
      if (g.granted()) {
        granted.add(g.topicName().value());
      } else {
        rejected.add(
            new WsMessages.RejectedTopic(
                g.topicName().value(), g.reason() == null ? "UNKNOWN" : g.reason().name()));
      }
    }

    if (granted.isEmpty()) {
      log.warn("ws_register_no_granted_topics workerId={} rejected={}", r.workerId(), rejected);
      return RegisterOutcome.failure("no-granted-topics", 4403);
    }

    int maxJobs = resolveEffectiveMaxJobs(authenticated, r.maxJobsActive());
    long jobTimeout =
        r.jobTimeoutMs() == null || r.jobTimeoutMs() <= 0
            ? DEFAULT_JOB_TIMEOUT_MS
            : r.jobTimeoutMs();

    String sdkVersion = extractMetadataString(r.metadata(), "version");
    Instant registeredAt = Instant.now();

    WorkerSession session =
        new WorkerSession(
            ws.getId(),
            r.workerId(),
            authenticated,
            granted,
            maxJobs,
            jobTimeout,
            ws,
            objectMapper,
            sdkVersion,
            registeredAt);

    registry.register(session);

    // Báo UI worker vừa online — kèm topics và timestamp heartbeat
    try {
      realtime.publishWorkerStatus(
          authenticated.environmentId(),
          r.workerId(),
          authenticated.serviceId(),
          "online",
          new ArrayList<>(granted),
          Instant.now());
    } catch (RuntimeException e) {
      log.warn("ui_broadcast_online_failed error={}", e.getMessage());
    }

    // Đảm bảo mỗi topic được cấp có 1 stream đang mở tới Zeebe.
    coordinator.ensureStreamsFor(granted);

    persistWorkerBestEffort(servicePrincipal, r, grants, maxJobs, jobTimeout);

    log.info(
        "ws_registered workerId={} sessionId={} granted={} rejected={}",
        r.workerId(),
        ws.getId(),
        granted,
        rejected);

    return RegisterOutcome.success(session, List.copyOf(granted), rejected);
  }

  // ============================================================
  // LIFECYCLE FORWARDING
  // ============================================================

  @Override
  public void onCapacity(String sessionId, int slots) {
    coordinator.onCapacity(sessionId, slots);
  }

  @Override
  public void onHeartbeat(String sessionId, List<Long> activeJobKeys) {
    coordinator.onHeartbeat(sessionId, activeJobKeys);
  }

  @Override
  public void onJobFinished(String sessionId, long jobKey) {
    coordinator.onJobFinished(sessionId, jobKey);
  }

  @Override
  public void onSessionClosed(String sessionId) {
    registry.remove(sessionId);
  }

  @Override
  public void closeAll(String reason) {
    for (WorkerSession s : registry.all()) {
      s.close(reason);
    }
  }

  @Override
  public void onContextPullResponse(WsMessages.ContextPullResponse response) {
    registry.completePull(response);
  }

  private static String extractMetadataString(Map<String, Object> meta, String key) {
    if (meta == null) return null;
    Object v = meta.get(key);
    if (v == null) return null;
    String s = String.valueOf(v).trim();
    return s.isEmpty() ? null : s;
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private AuthenticatedServiceResponse principalOf(WebSocketSession ws) {
    Object principal = ws.getAttributes().get(ApiKeyHandshakeInterceptor.ATTR_PRINCIPAL);
    return principal instanceof AuthenticatedServiceResponse asr ? asr : null;
  }

  private ServicePrincipal toServicePrincipal(AuthenticatedServiceResponse authenticated) {
    return new ServicePrincipal(
        ServiceId.of(authenticated.serviceId()),
        authenticated.serviceName(),
        authenticated.environmentId(),
        authenticated.ownerTeamId());
  }

  private void persistWorkerBestEffort(
      ServicePrincipal principal,
      WsMessages.Register r,
      List<WorkerTopicGrant> grants,
      int maxJobs,
      long jobTimeout) {
    try {
      workerLifecycle.register(
          new WorkerRegistration(
              WorkerId.of(r.workerId()),
              principal,
              grants,
              MaxJobs.of(maxJobs),
              JobTimeout.of(jobTimeout),
              r.metadata(),
              Instant.now()));
    } catch (RuntimeException e) {
      log.warn("ws_worker_persist_failed workerId={} error={}", r.workerId(), e.getMessage());
    }
  }

  /**
   * Tính effective capacity = MIN(policy, runtime).
   *
   * <p><b>Thứ tự ưu tiên:</b>
   *
   * <ol>
   *   <li>SDK báo maxJobsActive (runtime capability)
   *   <li>Service config maxConcurrentTasks (admin policy)
   *   <li>DEFAULT_MAX_JOBS (fallback khi cả 2 đều null)
   * </ol>
   *
   * <p>Kết quả = min(các giá trị khả dụng). Nếu SDK báo 100 nhưng service config là 10 → lấy 10.
   * Nếu SDK báo 5 nhưng service config 10 → lấy 5.
   */
  private int resolveEffectiveMaxJobs(
      AuthenticatedServiceResponse authenticated, Integer sdkReported) {

    Integer policyMax = authenticated.maxConcurrentTasks();

    int sdkValue = sdkReported == null || sdkReported <= 0 ? Integer.MAX_VALUE : sdkReported;

    int policyValue = policyMax == null || policyMax <= 0 ? Integer.MAX_VALUE : policyMax;

    int effective = Math.min(sdkValue, policyValue);

    // Fallback khi cả 2 đều không có
    if (effective == Integer.MAX_VALUE) {
      effective = DEFAULT_MAX_JOBS;
      log.warn(
          "worker_max_jobs_fallback serviceId={} workerId={} — neither SDK nor policy "
              + "provided maxJobsActive; using default {}",
          authenticated.serviceId(),
          "?",
          DEFAULT_MAX_JOBS);
    } else if (policyValue < sdkValue) {
      log.info(
          "worker_max_jobs_capped_by_policy serviceId={} sdkReported={} policyMax={} effective={}",
          authenticated.serviceId(),
          sdkReported,
          policyMax,
          effective);
    }

    return effective;
  }
}
