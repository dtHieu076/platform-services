package com.workflowplatform.core.jobgateway.application.ws;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class WorkerSessionRegistry {

  // @Lazy để phá vòng lặp Registry ⇄ Coordinator
  @Lazy private final FetchCoordinator coordinator;

  private final ConcurrentMap<String, WorkerSession> sessions = new ConcurrentHashMap<>();
  private final ConcurrentMap<String, String> workerIdToSession = new ConcurrentHashMap<>();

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
        coordinator.onSessionClosed(old);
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

  public void remove(String sessionId) {
    WorkerSession removed = sessions.remove(sessionId);
    if (removed == null) return;
    workerIdToSession.remove(removed.getWorkerId(), sessionId);
    coordinator.onSessionClosed(removed);
    log.info(
        "ws_session_removed sessionId={} workerId={} inFlight={}",
        sessionId,
        removed.getWorkerId(),
        removed.getInFlightJobs().get());
  }

  public Collection<WorkerSession> all() {
    return List.copyOf(sessions.values());
  }
}
