package com.workflowplatform.core.infrastructure.security;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.integration.ServiceCredentialEntity;
import com.workflowplatform.core.integration.ServiceCredentialRepository;
import com.workflowplatform.core.integration.ServiceEntity;
import com.workflowplatform.core.integration.ServiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Default implementation of {@link ApiKeyPrincipalResolver}.
 */
@Component
@RequiredArgsConstructor
public class ApiKeyPrincipalResolverImpl implements ApiKeyPrincipalResolver {

    private final ServiceCredentialRepository serviceCredentialRepository;
    private final ServiceRepository serviceRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public CurrentServicePrincipal resolve(String rawApiKey) {
        // Step 1: Split raw API key by the separator index to extract client ID and raw
        // secret
        int separatorIndex = rawApiKey == null ? -1 : rawApiKey.indexOf('.');
        if (separatorIndex <= 0) {
            throw BusinessException.of(ErrorCode.INVALID_API_KEY, "Malformed API key");
        }
        String clientId = rawApiKey.substring(0, separatorIndex);
        String rawSecret = rawApiKey.substring(separatorIndex + 1);

        // Step 2: Retrieve the active service credential from repository using the
        // client ID
        ServiceCredentialEntity credential = serviceCredentialRepository.findByClientIdAndStatus(clientId, "active")
                .orElseThrow(() -> BusinessException.of(ErrorCode.INVALID_API_KEY, "Unknown or revoked API key"));

        // Step 3: Check credential expiration directly comparing Instant timestamps
        if (credential.getExpiresAt() != null && credential.getExpiresAt().isBefore(Instant.now())) {
            throw BusinessException.of(ErrorCode.CREDENTIAL_EXPIRED, "API key has expired");
        }

        // Step 4: Verify the provided secret against the stored bcrypt hash
        if (!passwordEncoder.matches(rawSecret, credential.getSecretHash())) {
            throw BusinessException.of(ErrorCode.INVALID_API_KEY, "Invalid API key secret");
        }

        // Step 5: Fetch the associated service details and ensure its status is active
        ServiceEntity service = serviceRepository.findById(credential.getServiceId())
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        if (!"active".equals(service.getStatus())) {
            throw BusinessException.of(ErrorCode.SERVICE_NOT_AUTHORIZED, "Service is not active");
        }

        // Step 6: Map service details and return the authenticated service principal
        return new CurrentServicePrincipal(service.getId(), service.getName(), service.getOwnerTeamId(),
                service.getEnvironmentId());
    }
}