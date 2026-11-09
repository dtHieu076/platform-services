package com.workflowplatform.core.integration.integration.adapter;

import com.workflowplatform.core.integration.dto.ServiceContracts.AuthenticatedServiceResponse;
import com.workflowplatform.core.integration.integration.port.ServiceApiKeyAuthenticationPort;
import com.workflowplatform.core.integration.service.ServiceCredentialService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Adapter cross-module cho jobgateway: xác thực API key của Worker SDK. Delegate sang
 * ServiceCredentialService — nơi chứa logic verify thật.
 */
@Component
@RequiredArgsConstructor
public class ApiKeyServiceAuthenticationAdapter implements ServiceApiKeyAuthenticationPort {

    private final ServiceCredentialService credentialService;

    @Override
    public Optional<AuthenticatedServiceResponse> authenticate(String rawApiKey) {
        if (rawApiKey == null || rawApiKey.isBlank()) {
            return Optional.empty();
        }
        return credentialService.authenticate(rawApiKey.trim());
    }
}
