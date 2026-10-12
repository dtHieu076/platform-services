package com.workflowplatform.core.worker.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.worker.entity.Worker;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class WorkerRegistrationPolicy {

  public void requireSameOwner(Worker existing, UUID serviceId, UUID environmentId) {
    if (!existing.serviceId().equals(serviceId)
        || !existing.environmentId().equals(environmentId)) {
      throw BusinessException.of(
          ErrorCode.WORKER_ID_OWNED_BY_ANOTHER_SERVICE,
          "Worker ID '"
              + existing.workerId()
              + "' đã thuộc về Service khác "
              + "trong cùng environment.");
    }
  }
}
