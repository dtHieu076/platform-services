package com.workflowplatform.core.worker.mapper;

import com.workflowplatform.core.worker.dto.response.ActiveWorkerResponse;
import com.workflowplatform.core.worker.dto.response.WorkerResponse;
import com.workflowplatform.core.worker.entity.Worker;

public final class WorkerMapper {

  private WorkerMapper() {}

  public static WorkerResponse toResponse(Worker worker) {
    if (worker == null) {
      return null;
    }
    return new WorkerResponse(
        worker.workerId(),
        worker.serviceId(),
        worker.serviceName(),
        worker.grantedTopics(),
        worker.maxJobs(),
        worker.jobTimeoutMs(),
        worker.registeredAt(),
        worker.metadata(),
        worker.lastHeartbeat());
  }

  public static ActiveWorkerResponse toActiveResponse(Worker worker) {
    if (worker == null) {
      return null;
    }
    return new ActiveWorkerResponse(
        worker.workerId(),
        worker.serviceId(),
        worker.environmentId(),
        worker.serviceName(),
        worker.grantedTopics(),
        worker.maxJobs(),
        worker.jobTimeoutMs(),
        worker.registeredAt(),
        worker.metadata(),
        worker.lastHeartbeat());
  }
}
