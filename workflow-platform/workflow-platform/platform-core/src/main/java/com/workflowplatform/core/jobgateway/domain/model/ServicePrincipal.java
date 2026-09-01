package com.workflowplatform.core.jobgateway.domain.model;

import com.workflowplatform.core.jobgateway.domain.valueobject.ServiceId;
import java.util.Objects;
import java.util.UUID;

public record ServicePrincipal(ServiceId serviceId, String serviceName, UUID environmentId, UUID ownerTeamId) {
    public ServicePrincipal {
        Objects.requireNonNull(serviceId, "serviceId");
        Objects.requireNonNull(environmentId, "environmentId");
    }
}
