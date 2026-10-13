package com.workflowplatform.core.jobgateway.integration.adapter;

import com.workflowplatform.core.jobgateway.domain.model.WorkerRegistration;
import com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant;
import com.workflowplatform.core.jobgateway.integration.WorkerLifecyclePort;
import com.workflowplatform.core.worker.dto.request.RefreshWorkerHeartbeatRequest;
import com.workflowplatform.core.worker.dto.request.RegisterWorkerRequest;
import com.workflowplatform.core.worker.dto.response.ActiveWorkerResponse;
import com.workflowplatform.core.worker.dto.response.WorkerHeartbeatResponse;
import com.workflowplatform.core.worker.service.WorkerCommandService;
import com.workflowplatform.core.worker.service.WorkerQueryService;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class WorkerLifecycleAdapter implements WorkerLifecyclePort {

  private final WorkerCommandService workerCommands;
  private final WorkerQueryService workerQueries;

  // ============================================================
  // REGISTER
  // ============================================================

  @Override
  public ActiveWorker register(WorkerRegistration registration) {
    var principal = registration.servicePrincipal();

    RegisterWorkerRequest request =
        new RegisterWorkerRequest(
            registration.workerId().value(),
            principal.serviceId().value(),
            principal.environmentId(),
            principal.serviceName(),
            registration.topicGrants().stream()
                .filter(WorkerTopicGrant::granted)
                .map(grant -> grant.topicName().value())
                .toList(),
            registration.maxJobs().value(),
            registration.jobTimeout().millis(),
            registration.metadata(),
            registration.registeredAt());

    ActiveWorkerResponse response = workerCommands.register(request);
    return toActiveWorker(response);
  }

  // ============================================================
  // FIND ACTIVE
  // ============================================================

  @Override
  public Optional<ActiveWorker> findActive(String workerId) {
    return workerQueries.findActiveById(workerId).map(this::toActiveWorker);
  }

  // ============================================================
  // HEARTBEAT
  // ============================================================

  @Override
  public HeartbeatResult heartbeat(
      String workerId,
      UUID serviceId,
      UUID environmentId,
      Map<String, Object> metadata,
      Instant heartbeatAt) {

    RefreshWorkerHeartbeatRequest request =
        new RefreshWorkerHeartbeatRequest(
            workerId, serviceId, environmentId, metadata, heartbeatAt);

    WorkerHeartbeatResponse response = workerCommands.refreshHeartbeat(request);

    return new HeartbeatResult(
        response.acknowledged(), response.requiresReregister(), response.lastHeartbeat());
  }

  @Override
  public void unregister(String workerId) {
    if (workerId == null || workerId.isBlank()) return;
    workerCommands.unregister(workerId);
  }

  @Override
  public void markDisconnected(String workerId, Instant at) {
    if (workerId == null || workerId.isBlank()) return;
    workerCommands.markDisconnected(workerId, at);
  }

  // ============================================================
  // MAPPING
  // ============================================================

  private ActiveWorker toActiveWorker(ActiveWorkerResponse view) {
    return new ActiveWorker(
        view.workerId(),
        view.serviceId(),
        view.environmentId(),
        view.grantedTopics(),
        view.registeredAt(),
        view.lastHeartbeat());
  }
}
