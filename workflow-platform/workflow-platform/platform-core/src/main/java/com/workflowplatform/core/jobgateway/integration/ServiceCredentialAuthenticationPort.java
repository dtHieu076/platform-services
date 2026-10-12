package com.workflowplatform.core.jobgateway.integration;

import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;
import com.workflowplatform.core.jobgateway.domain.valueobject.ApiKey;

public interface ServiceCredentialAuthenticationPort {
  ServicePrincipal authenticate(ApiKey apiKey, String environment);
}
