package com.workflowplatform.core.jobgateway.application.port.out;

import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;

public interface RateLimitPort {
    void check(ServicePrincipal principal, String action);
}
