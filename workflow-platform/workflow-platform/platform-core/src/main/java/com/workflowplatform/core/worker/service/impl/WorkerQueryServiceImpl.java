package com.workflowplatform.core.worker.service.impl;

import com.workflowplatform.core.worker.dto.request.ListWorkersRequest;
import com.workflowplatform.core.worker.dto.response.ActiveWorkerResponse;
import com.workflowplatform.core.worker.dto.response.WorkerResponse;
import com.workflowplatform.core.worker.mapper.WorkerMapper;
import com.workflowplatform.core.worker.policy.WorkerFilterPolicy;
import com.workflowplatform.core.worker.repository.WorkerRepository;
import com.workflowplatform.core.worker.service.WorkerQueryService;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkerQueryServiceImpl implements WorkerQueryService {

  private final WorkerRepository registry;
  private final WorkerFilterPolicy filterPolicy;

  // ============================================================
  // 1. LIST
  // ============================================================

  @Override
  public List<WorkerResponse> list(ListWorkersRequest request) {
    Objects.requireNonNull(request, "request");

    // environment là String → resolve ở controller. Service chỉ nhận UUID.
    // → Cần thêm field environmentId vào ListWorkersRequest.
    UUID environmentId = request.environmentId();

    return registry.findActiveWorkers().stream()
        .filter(worker -> filterPolicy.matchesEnvironment(worker, environmentId))
        .filter(worker -> filterPolicy.matchesService(worker, request.serviceId()))
        .filter(worker -> filterPolicy.matchesTopic(worker, request.topic()))
        .map(WorkerMapper::toResponse)
        .toList();
  }

  // ============================================================
  // 2. FIND ACTIVE BY ID
  // ============================================================

  @Override
  public Optional<ActiveWorkerResponse> findActiveById(String workerId) {
    if (workerId == null || workerId.isBlank()) {
      return Optional.empty();
    }
    return registry.findActiveById(workerId).map(WorkerMapper::toActiveResponse);
  }
}
