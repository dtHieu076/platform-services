package com.workflowplatform.core.worker.domain.policy;

import com.workflowplatform.core.worker.domain.model.Worker;
import com.workflowplatform.core.worker.domain.valueobject.EnvironmentId;
import com.workflowplatform.core.worker.domain.valueobject.ServiceId;

public final class WorkerRegistrationPolicy {
    public void requireSameOwner(Worker existing, ServiceId serviceId, EnvironmentId environmentId) {
        if (!existing.serviceId().equals(serviceId) || !existing.environmentId().equals(environmentId)) {
            throw new IllegalStateException("WORKER_ID_OWNED_BY_ANOTHER_SERVICE");
        }
    }
}
