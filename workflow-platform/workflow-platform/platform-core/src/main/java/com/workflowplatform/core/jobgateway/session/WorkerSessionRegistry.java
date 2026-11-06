package com.workflowplatform.core.jobgateway.session;

import com.workflowplatform.core.jobgateway.dto.WsMessages;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class WorkerSessionRegistry {

  private final ObjectProvider<WorkerStreamCoordinator> coordinatorProvider;

  private final ConcurrentMap<String, WorkerSession> sessions = new ConcurrentHashMap<>();
  private final ConcurrentMap<String, String> workerIdToSession = new ConcurrentHashMap<>();
  private final ConcurrentMap<Long, String> jobKeyToWorkerId = new ConcurrentHashMap<>();
  private final ConcurrentMap<String, PendingPull> pendingPulls = new ConcurrentHashMap<>();

  private record PendingPull(
      String workerId, CompletableFuture<WsMessages.ContextPullResponse> future) {}

  public WorkerSessionRegistry(ObjectProvider<WorkerStreamCoordinator> coordinatorProvider) {
    this.coordinatorProvider = coordinatorProvider;
  }

  public void register(WorkerSession session) {
    String previous = workerIdToSession.put(session.getWorkerId(), session.getSessionId());
    if (previous != null && !previous.equals(session.getSessionId())) {
      WorkerSession old = sessions.remove(previous);
      if (old != null) {
        log.info(
            "ws_session_replaced oldSessionId={} newSessionId={} workerId={}",
            previous,
            session.getSessionId(),
            session.getWorkerId());
        old.close("replaced-by-new-session");
        coordinatorProvider.getObject().onSessionClosed(old);
      }
    }
    sessions.put(session.getSessionId(), session);
    log.info(
        "ws_session_registered sessionId={} workerId={} grantedTopics={}",
        session.getSessionId(),
        session.getWorkerId(),
        session.getGrantedTopics());
  }

  public Optional<WorkerSession> find(String sessionId) {
    return Optional.ofNullable(sessions.get(sessionId));
  }

  public List<WorkerSession> findByServiceId(String serviceId) {
    if (serviceId == null || serviceId.isBlank()) {
      return List.of();
    }
    return sessions.values().stream()
        .filter(
            s -> {
              var principal = s.getPrincipal();
              return principal != null
                  && principal.serviceId() != null
                  && serviceId.equals(principal.serviceId().toString());
            })
        .toList();
  }

  public void remove(String sessionId) {
    WorkerSession removed = sessions.remove(sessionId);
    if (removed == null) return;
    workerIdToSession.remove(removed.getWorkerId(), sessionId);
    coordinatorProvider.getObject().onSessionClosed(removed);
    log.info(
        "ws_session_removed sessionId={} workerId={} inFlight={}",
        sessionId,
        removed.getWorkerId(),
        removed.getInFlightJobs().get());
  }

  public Collection<WorkerSession> all() {
    return List.copyOf(sessions.values());
  }

  // ============================================================
  // Stream dispatch — chọn session nhận job
  // ============================================================

  /**
   * Chọn 1 session có topic được cấp, chưa đóng, còn capacity. Ưu tiên session có ít in-flight job
   * nhất (least-loaded).
   *
   * <p>Trả về empty nếu không có session nào phù hợp — caller phải chấp nhận job bị "trả lại"
   * (không complete/fail), Zeebe sẽ redeliver sau lock timeout.
   */
  public Optional<WorkerSession> selectForDispatch(String topic) {
    if (topic == null || topic.isBlank()) {
      return Optional.empty();
    }
    return sessions.values().stream()
        .filter(s -> !s.isClosed())
        .filter(s -> s.getGrantedTopics().contains(topic))
        .filter(s -> s.requestableSlots() > 0)
        .min(Comparator.comparingInt(s -> s.getInFlightJobs().get()));
  }

  /** Tổng số slot còn trống của tất cả session có topic — dùng để tính buffer stream. */
  public int totalRequestableSlots(String topic) {
    return sessions.values().stream()
        .filter(s -> !s.isClosed())
        .filter(s -> s.getGrantedTopics().contains(topic))
        .mapToInt(WorkerSession::requestableSlots)
        .sum();
  }

  /** Tổng maxJobsActive của tất cả session có topic — dùng khi mở stream lần đầu. */
  public int totalMaxJobsActive(String topic) {
    return sessions.values().stream()
        .filter(s -> !s.isClosed())
        .filter(s -> s.getGrantedTopics().contains(topic))
        .mapToInt(WorkerSession::getMaxJobsActive)
        .sum();
  }

  /** Có session nào đang cần topic này không — dùng để quyết định đóng stream. */
  public boolean hasAnySessionForTopic(String topic) {
    return sessions.values().stream()
        .anyMatch(s -> !s.isClosed() && s.getGrantedTopics().contains(topic));
  }

  /** Danh sách topic mà các session đang cần — dùng để dọn stream dư thừa. */
  public java.util.Set<String> activeTopics() {
    return sessions.values().stream()
        .filter(s -> !s.isClosed())
        .flatMap(s -> s.getGrantedTopics().stream())
        .collect(java.util.stream.Collectors.toUnmodifiableSet());
  }

  public void trackJobDispatch(long jobKey, String workerId) {
    if (workerId == null || workerId.isBlank()) {
      return;
    }
    jobKeyToWorkerId.put(jobKey, workerId);
  }

  public Optional<String> findWorkerIdByJobKey(long jobKey) {
    return Optional.ofNullable(jobKeyToWorkerId.get(jobKey));
  }

  public void forgetJob(long jobKey) {
    jobKeyToWorkerId.remove(jobKey);
  }

  public java.util.concurrent.CompletableFuture<WsMessages.ContextPullResponse> registerPendingPull(
      String requestId, String workerId) {
    var future = new java.util.concurrent.CompletableFuture<WsMessages.ContextPullResponse>();
    pendingPulls.put(requestId, new PendingPull(workerId, future));
    return future;
  }

  public void completePull(WsMessages.ContextPullResponse response) {
    PendingPull pending = pendingPulls.remove(response.requestId());
    if (pending != null) {
      pending.future().complete(response);
    }
  }

  public void failPendingPulls(String workerId, String reason) {
    pendingPulls.forEach(
        (requestId, pending) -> {
          if (workerId.equals(pending.workerId())) {
            pendingPulls.remove(requestId);
            pending.future().completeExceptionally(new IllegalStateException(reason));
          }
        });
  }

  public Optional<WorkerSession> activeSessionForJobKey(long jobKey) {
    String workerId = jobKeyToWorkerId.get(jobKey);
    if (workerId == null) return Optional.empty();
    String sessionId = workerIdToSession.get(workerId);
    if (sessionId == null) return Optional.empty();
    return find(sessionId);
  }
}
