package com.workflowplatform.core.jobgateway.interfaces.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.integration.application.result.AuthenticatedService;
import com.workflowplatform.core.jobgateway.application.port.out.JobCommandPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceWorkerAuthorizationPort;
import com.workflowplatform.core.jobgateway.application.port.out.WorkerLifecyclePort;
import com.workflowplatform.core.jobgateway.application.ws.FetchCoordinator;
import com.workflowplatform.core.jobgateway.application.ws.WorkerSession;
import com.workflowplatform.core.jobgateway.application.ws.WorkerSessionRegistry;
import com.workflowplatform.core.jobgateway.application.ws.message.WsMessages;
import com.workflowplatform.core.jobgateway.domain.model.JobGatewayCommandResult;
import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;
import com.workflowplatform.core.jobgateway.domain.model.WorkerRegistration;
import com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.RetryBackoff;
import com.workflowplatform.core.jobgateway.domain.valueobject.ServiceId;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import com.workflowplatform.core.jobgateway.domain.valueobject.WorkerId;
import com.workflowplatform.core.jobgateway.infrastructure.ws.ApiKeyHandshakeInterceptor;
import java.io.IOException;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
public class WorkerWebSocketHandler extends TextWebSocketHandler {

  private final WorkerSessionRegistry registry;
  private final FetchCoordinator coordinator;
  private final ServiceWorkerAuthorizationPort authorization;
  private final JobCommandPort jobs;
  private final ObjectMapper objectMapper;
  private final WorkerLifecyclePort workerLifecycle;

  @Override
  public void afterConnectionEstablished(WebSocketSession session) {
    log.info("ws_connection_established sessionId={}", session.getId());
  }

  @Override
  protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
    WsMessages.Incoming incoming;
    try {
      incoming = objectMapper.readValue(message.getPayload(), WsMessages.Incoming.class);
    } catch (Exception e) {
      log.warn("ws_bad_message sessionId={} error={}", session.getId(), e.getMessage());
      session.close(new CloseStatus(4400, "bad-message"));
      return;
    }

    switch (incoming) {
      case WsMessages.Register r -> handleRegister(session, r);
      case WsMessages.Capacity c -> coordinator.onCapacity(session.getId(), c.availableSlots());
      case WsMessages.Complete c -> handleComplete(session, c);
      case WsMessages.Fail f -> handleFail(session, f);
      case WsMessages.BpmnError e -> handleBpmnError(session, e);
      case WsMessages.Heartbeat h -> coordinator.onHeartbeat(session.getId(), h.activeJobKeys());
      case WsMessages.Deregister d -> {
        log.info("ws_deregister sessionId={} reason={}", session.getId(), d.reason());
        session.close(new CloseStatus(1000, "deregister"));
      }
      case WsMessages.Pong p -> {
        /* alive */
      }
    }
  }

  @Override
  public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    registry.remove(session.getId());
    log.info(
        "ws_connection_closed sessionId={} code={} reason={}",
        session.getId(),
        status.getCode(),
        status.getReason());
  }

  @Override
  public void handleTransportError(WebSocketSession session, Throwable exception) {
    log.warn("ws_transport_error sessionId={} error={}", session.getId(), exception.getMessage());
    registry.remove(session.getId());
  }

  // ============================================================
  // Handlers
  // ============================================================

  private void handleRegister(WebSocketSession session, WsMessages.Register r) {

    AuthenticatedService authenticated =
        (AuthenticatedService)
            session.getAttributes().get(ApiKeyHandshakeInterceptor.ATTR_PRINCIPAL);

    if (authenticated == null) {
      closeQuietly(session, 4401, "unauthenticated");
      return;
    }
    if (r.workerId() == null || r.workerId().isBlank()) {
      closeQuietly(session, 4400, "missing-worker-id");
      return;
    }
    if (r.topics() == null || r.topics().isEmpty()) {
      closeQuietly(session, 4400, "missing-topics");
      return;
    }

    // Adapt AuthenticatedService → ServicePrincipal (jobgateway domain type)
    ServicePrincipal servicePrincipal =
        new ServicePrincipal(
            ServiceId.of(authenticated.serviceId()),
            authenticated.serviceName(),
            authenticated.environmentId(),
            authenticated.ownerTeamId());

    List<TopicName> requested = r.topics().stream().map(TopicName::of).toList();
    List<WorkerTopicGrant> grants = authorization.evaluateTopicGrants(servicePrincipal, requested);

    Set<String> granted = new HashSet<>();
    List<WsMessages.RejectedTopic> rejected = new java.util.ArrayList<>();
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
      sendSafe(session, WsMessages.ReRegisterRequired.of("no-granted-topics"));
      closeQuietly(session, 4403, "no-granted-topics");
      return;
    }

    int maxJobs = r.maxJobsActive() == null || r.maxJobsActive() <= 0 ? 10 : r.maxJobsActive();
    long jobTimeout =
        r.jobTimeoutMs() == null || r.jobTimeoutMs() <= 0 ? 300_000L : r.jobTimeoutMs();

    // WorkerSession needs AuthenticatedService (per its constructor)
    WorkerSession ws =
        new WorkerSession(
            session.getId(),
            r.workerId(),
            authenticated,
            granted,
            maxJobs,
            jobTimeout,
            session,
            objectMapper);
    registry.register(ws);

    // Best-effort cross-pod persist; failure is non-fatal
    try {
      workerLifecycle.register(
          new WorkerRegistration(
              WorkerId.of(r.workerId()),
              servicePrincipal,
              grants,
              MaxJobs.of(maxJobs),
              JobTimeout.of(jobTimeout),
              r.metadata(),
              Instant.now()));
    } catch (RuntimeException e) {
      log.warn("ws_worker_persist_failed workerId={} error={}", r.workerId(), e.getMessage());
    }

    ws.send(WsMessages.Registered.of(session.getId(), List.copyOf(granted), rejected));
    log.info(
        "ws_registered workerId={} sessionId={} granted={} rejected={}",
        r.workerId(),
        session.getId(),
        granted,
        rejected);
  }

  private void handleComplete(WebSocketSession session, WsMessages.Complete c) {
    try {
      JobGatewayCommandResult ignored = jobs.complete(JobKey.of(c.jobKey()), c.variables());
      coordinator.onJobFinished(session.getId(), c.jobKey());
    } catch (RuntimeException e) {
      log.warn(
          "ws_complete_failed sessionId={} jobKey={} error={}",
          session.getId(),
          c.jobKey(),
          e.getMessage());
    }
  }

  private void handleFail(WebSocketSession session, WsMessages.Fail f) {
    try {
      JobGatewayCommandResult ignored =
          jobs.fail(
              JobKey.of(f.jobKey()),
              f.errorMessage(),
              f.errorDetails(),
              RetryBackoff.of(f.retryBackoffMs()));
      coordinator.onJobFinished(session.getId(), f.jobKey());
    } catch (RuntimeException e) {
      log.warn(
          "ws_fail_failed sessionId={} jobKey={} error={}",
          session.getId(),
          f.jobKey(),
          e.getMessage());
    }
  }

  private void handleBpmnError(WebSocketSession session, WsMessages.BpmnError e) {
    try {
      JobGatewayCommandResult ignored =
          jobs.throwBpmnError(
              JobKey.of(e.jobKey()), e.errorCode(), e.errorMessage(), e.variables());
      coordinator.onJobFinished(session.getId(), e.jobKey());
    } catch (RuntimeException ex) {
      log.warn(
          "ws_bpmn_error_failed sessionId={} jobKey={} error={}",
          session.getId(),
          e.jobKey(),
          ex.getMessage());
    }
  }

  private String toJson(Object o) {
    try {
      return objectMapper.writeValueAsString(o);
    } catch (Exception e) {
      return "{}";
    }
  }

  private void sendSafe(WebSocketSession session, Object message) {
    try {
      session.sendMessage(new TextMessage(toJson(message)));
    } catch (IOException e) {
      log.warn("ws_send_failed sessionId={} error={}", session.getId(), e.getMessage());
    }
  }

  private void closeQuietly(WebSocketSession session, int code, String reason) {
    try {
      session.close(new CloseStatus(code, reason));
    } catch (Exception ignored) {
    }
  }
}
