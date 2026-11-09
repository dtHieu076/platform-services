package com.workflowplatform.core.jobgateway.integration.adapter;

import com.workflowplatform.core.integration.dto.ServiceContracts.AuthenticatedServiceResponse;
import com.workflowplatform.core.integration.integration.port.ServiceApiKeyAuthenticationPort;
import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;
import com.workflowplatform.core.jobgateway.domain.valueobject.ApiKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.ServiceId;
import com.workflowplatform.core.jobgateway.integration.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class IntegrationServiceCredentialAuthenticationAdapter
        implements ServiceCredentialAuthenticationPort {

    private final ServiceApiKeyAuthenticationPort apiKeyAuthentication;
    private final EnvironmentResolver environments;

    @Override
    public ServicePrincipal authenticate(ApiKey apiKey, String environment) {
        Objects.requireNonNull(apiKey, "apiKey must not be null");
        Objects.requireNonNull(environment, "environment must not be null");

        UUID requestedEnvironmentId = environments.resolve(environment);

        AuthenticatedServiceResponse service = apiKeyAuthentication
                .authenticate(apiKey.value())
                .orElseThrow(
                        () -> BusinessException.of(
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