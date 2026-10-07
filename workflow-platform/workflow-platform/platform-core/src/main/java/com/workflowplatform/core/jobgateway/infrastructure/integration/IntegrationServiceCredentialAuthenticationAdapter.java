package com.workflowplatform.core.jobgateway.infrastructure.integration;

import com.workflowplatform.core.integration.application.port.out.ServiceApiKeyAuthenticationPort;
import com.workflowplatform.core.integration.application.result.AuthenticatedService;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;
import com.workflowplatform.core.jobgateway.domain.valueobject.ApiKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.ServiceId;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import java.util.Objects;
import java.util.UUID;

public final class IntegrationServiceCredentialAuthenticationAdapter
    implements ServiceCredentialAuthenticationPort {

  private final ServiceApiKeyAuthenticationPort apiKeyAuthentication;
  private final EnvironmentResolver environments;

  public IntegrationServiceCredentialAuthenticationAdapter(
      ServiceApiKeyAuthenticationPort apiKeyAuthentication, EnvironmentResolver environments) {
    this.apiKeyAuthentication =
        Objects.requireNonNull(apiKeyAuthentication, "apiKeyAuthentication");
    this.environments = Objects.requireNonNull(environments, "environments");
  }

  @Override
  public ServicePrincipal authenticate(ApiKey apiKey, String environment) {
    Objects.requireNonNull(apiKey, "apiKey must not be null");
    Objects.requireNonNull(environment, "environment must not be null");

    UUID requestedEnvironmentId = environments.resolve(environment);

    AuthenticatedService service =
        apiKeyAuthentication
            .authenticate(apiKey.value())
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.UNAUTHENTICATED, "API key không hợp lệ hoặc đã hết hạn"));

    if (!service.environmentId().equals(requestedEnvironmentId)) {
      throw BusinessException.of(
          ErrorCode.SERVICE_NOT_AUTHORIZED,
          "Service không thuộc environment yêu cầu. "
              + "Kiểm tra header X-Environment và credential.");
    }

    return new ServicePrincipal(
        ServiceId.of(service.serviceId()),
        service.serviceName(),
        service.environmentId(),
        service.ownerTeamId());
  }
}
