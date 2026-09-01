package com.workflowplatform.core.jobgateway.infrastructure.integration;

import com.workflowplatform.core.jobgateway.application.port.out.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;
import com.workflowplatform.core.jobgateway.domain.valueobject.ApiKey;

public final class IntegrationServiceCredentialAuthenticationAdapter implements ServiceCredentialAuthenticationPort {
    @Override
    public ServicePrincipal authenticate(ApiKey apiKey, String environment) {
        throw new UnsupportedOperationException("Service credential authentication must be wired to integration through a stable port");
    }
}
