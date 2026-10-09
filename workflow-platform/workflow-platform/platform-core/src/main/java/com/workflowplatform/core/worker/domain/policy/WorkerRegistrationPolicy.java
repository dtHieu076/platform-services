package com.workflowplatform.core.worker.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.worker.domain.model.Worker;
import com.workflowplatform.core.worker.domain.valueobject.EnvironmentId;
import com.workflowplatform.core.worker.domain.valueobject.ServiceId;
import org.springframework.stereotype.Component;

@Component
public final class WorkerRegistrationPolicy {

  public void requireSameOwner(Worker existing, ServiceId serviceId, EnvironmentId environmentId) {
    if (!existing.serviceId().equals(serviceId)
        || !existing.environmentId().equals(environmentId)) {
      throw BusinessException.of(
          ErrorCode.WORKER_ID_OWNED_BY_ANOTHER_SERVICE,
          "Worker ID '"
              + existing.workerId().value()
              + "' đã thuộc về Service khác trong cùng environment.");
    }
  }
}
