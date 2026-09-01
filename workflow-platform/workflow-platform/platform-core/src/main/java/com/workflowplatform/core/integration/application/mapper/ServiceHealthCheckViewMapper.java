package com.workflowplatform.core.integration.application.mapper;

import com.workflowplatform.core.integration.application.view.ServiceHealthCheckView;
import com.workflowplatform.core.integration.domain.model.ServiceHealthCheck;

public final class ServiceHealthCheckViewMapper {
    public ServiceHealthCheckView toView(ServiceHealthCheck healthCheck) {
        return new ServiceHealthCheckView(
                healthCheck.id(),
                healthCheck.serviceId(),
                healthCheck.status().dbValue(),
                healthCheck.message(),
                healthCheck.latencyMs(),
                healthCheck.metadata(),
                healthCheck.checkedAt());
    }
}
