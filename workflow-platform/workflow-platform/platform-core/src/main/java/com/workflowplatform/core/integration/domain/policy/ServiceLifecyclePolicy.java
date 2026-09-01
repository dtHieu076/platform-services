package com.workflowplatform.core.integration.domain.policy;

import com.workflowplatform.core.integration.domain.valueobject.ServiceStatus;

public final class ServiceLifecyclePolicy {
    public void validateCanActivate(ServiceStatus currentStatus) {
        if (currentStatus == ServiceStatus.DELETED) {
            throw new IllegalStateException("SERVICE_DELETED");
        }
    }

    public void validateCanDelete(ServiceStatus currentStatus) {
        if (currentStatus == ServiceStatus.DELETED) {
            throw new IllegalStateException("SERVICE_ALREADY_DELETED");
        }
    }
}
