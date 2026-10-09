package com.workflowplatform.core.worker.domain.policy;

import com.workflowplatform.core.worker.domain.model.Worker;
import com.workflowplatform.core.worker.domain.valueobject.EnvironmentId;
import com.workflowplatform.core.worker.domain.valueobject.ServiceId;
import org.springframework.stereotype.Component;

@Component
public final class WorkerHeartbeatPolicy {
  public void requireOwner(Worker worker, ServiceId serviceId, EnvironmentId environmentId) {
    if (!worker.serviceId().equals(serviceId) || !worker.environmentId().equals(environmentId)) {
      throw new IllegalStateException("WORKER_OWNER_MISMATCH");
    }
  }
}
