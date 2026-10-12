package com.workflowplatform.core.worker.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.worker.entity.Worker;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class WorkerHeartbeatPolicy {

  public void requireOwner(Worker worker, UUID serviceId, UUID environmentId) {
    if (!worker.serviceId().equals(serviceId) || !worker.environmentId().equals(environmentId)) {
      throw BusinessException.of(
          ErrorCode.WORKER_ID_OWNED_BY_ANOTHER_SERVICE, "WORKER_OWNER_MISMATCH");
    }
  }
}
