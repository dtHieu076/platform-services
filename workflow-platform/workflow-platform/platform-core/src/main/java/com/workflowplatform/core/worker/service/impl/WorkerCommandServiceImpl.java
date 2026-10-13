package com.workflowplatform.core.worker.service.impl;

import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.worker.dto.request.RefreshWorkerHeartbeatRequest;
import com.workflowplatform.core.worker.dto.request.RegisterWorkerRequest;
import com.workflowplatform.core.worker.dto.response.ActiveWorkerResponse;
import com.workflowplatform.core.worker.dto.response.WorkerHeartbeatResponse;
import com.workflowplatform.core.worker.entity.Worker;
import com.workflowplatform.core.worker.mapper.WorkerMapper;
import com.workflowplatform.core.worker.policy.WorkerHeartbeatPolicy;
import com.workflowplatform.core.worker.policy.WorkerRegistrationPolicy;
import com.workflowplatform.core.worker.repository.WorkerRepository;
import com.workflowplatform.core.worker.service.WorkerCommandService;
import java.time.Instant;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorkerCommandServiceImpl implements WorkerCommandService {

  private final WorkerRepository registry;
  private final WorkerRegistrationPolicy registrationPolicy;
  private final WorkerHeartbeatPolicy heartbeatPolicy;
  private final ClockPort clock;

  // ============================================================
  // 1. REGISTER
  // ============================================================

  @Override
  public ActiveWorkerResponse register(RegisterWorkerRequest request) {
    Objects.requireNonNull(request, "request");

    // Nếu worker ID đã tồn tại → phải cùng owner (service + environment)
    registry
        .findActiveById(request.workerId())
        .ifPresent(
            existing ->
                registrationPolicy.requireSameOwner(
                    existing, request.serviceId(), request.environmentId()));

    Instant registeredAt = request.registeredAt() == null ? clock.now() : request.registeredAt();

    Worker worker =
        new Worker(
            request.workerId(),
            request.serviceId(),
            request.environmentId(),
            request.serviceName(),
            request.grantedTopics(),
            request.maxJobs(),
            request.jobTimeoutMs(),
            registeredAt,
            request.metadata(),
            registeredAt,
            null);

    return WorkerMapper.toActiveResponse(registry.register(worker));
  }

  // ============================================================
  // 2. REFRESH HEARTBEAT
  // ============================================================

  @Override
  public WorkerHeartbeatResponse refreshHeartbeat(RefreshWorkerHeartbeatRequest request) {
    Objects.requireNonNull(request, "request");

    // Nếu không có worker → yêu cầu re-register
    var existing = registry.findActiveById(request.workerId());
    if (existing.isEmpty()) {
      return WorkerHeartbeatResponse.notRegistered();
    }

    // Policy check owner — tránh service A heartbeat cho worker của service B
    heartbeatPolicy.requireOwner(existing.get(), request.serviceId(), request.environmentId());

    Instant heartbeatAt = request.heartbeatAt() == null ? clock.now() : request.heartbeatAt();

    return registry
        .refreshHeartbeat(
            request.workerId(),
            request.serviceId(),
            request.environmentId(),
            request.metadata(),
            heartbeatAt)
        .map(worker -> WorkerHeartbeatResponse.acknowledged(worker.lastHeartbeat()))
        .orElseGet(WorkerHeartbeatResponse::notRegistered);
  }

  @Override
  public void unregister(String workerId) {
    if (workerId == null || workerId.isBlank()) return;
    registry.remove(workerId);
  }

  @Override
  public void markDisconnected(String workerId, Instant at) {
    if (workerId == null || workerId.isBlank()) return;
    Instant effectiveAt = at != null ? at : clock.now();
    registry.markDisconnected(workerId, effectiveAt);
  }
}
