package com.workflowplatform.core.worker.repository.redis;

import com.workflowplatform.core.worker.entity.Worker;
import org.springframework.stereotype.Component;

@Component
public class WorkerRegistryEntryMapper {

  public WorkerRegistryEntry toEntry(Worker worker) {
    return new WorkerRegistryEntry(
        worker.workerId(),
        worker.serviceId(),
        worker.environmentId(),
        worker.serviceName(),
        worker.grantedTopics(),
        worker.maxJobs(),
        worker.jobTimeoutMs(),
        worker.registeredAt(),
        worker.metadata(),
        worker.lastHeartbeat(),
        worker.disconnectedAt());
  }

  public Worker toDomain(WorkerRegistryEntry entry) {
    return new Worker(
        entry.workerId(),
        entry.serviceId(),
        entry.environmentId(),
        entry.serviceName(),
        entry.grantedTopics(),
        entry.maxJobs(),
        entry.jobTimeoutMs(),
        entry.registeredAt(),
        entry.metadata(),
        entry.lastHeartbeat(),
        entry.disconnectedAt());
  }
}
