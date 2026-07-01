package com.yourplatform.core.infrastructure.security;

import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.integration.ServiceCredentialEntity;
import com.yourplatform.core.integration.ServiceCredentialRepository;
import com.yourplatform.core.integration.ServiceEntity;
import com.yourplatform.core.integration.ServiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

/**
 * Default implementation of {@link ApiKeyPrincipalResolver}. API keys are
 * formatted as "{clientId}.{rawSecret}"; the secret is verified against the
 * bcrypt hash stored in service_credentials (UC-34), never in plain text.
 */
@Component
@RequiredArgsConstructor
public class ApiKeyPrincipalResolverImpl implements ApiKeyPrincipalResolver {

    private final ServiceCredentialRepository serviceCredentialRepository;
    private final ServiceRepository serviceRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public CurrentServicePrincipal resolve(String rawApiKey) {
        // Step 1: split "{clientId}.{secret}" format
        int separatorIndex = rawApiKey == null ? -1 : rawApiKey.indexOf('.');
        if (separatorIndex <= 0) {
            throw BusinessException.of(ErrorCode.INVALID_API_KEY, "Malformed API key");
        }
        String clientId = rawApiKey.substring(0, separatorIndex);
        String rawSecret = rawApiKey.substring(separatorIndex + 1);

        // Step 2: load the credential by client id
        ServiceCredentialEntity credential = serviceCredentialRepository.findByClientIdAndStatus(clientId, "active")
                .orElseThrow(() -> BusinessException.of(ErrorCode.INVALID_API_KEY, "Unknown or revoked API key"));

        // Step 3: check expiration
        if (credential.getExpiresAt() != null && credential.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw BusinessException.of(ErrorCode.CREDENTIAL_EXPIRED, "API key has expired");
        }

        // Step 4: verify the secret against the stored bcrypt hash
        if (!passwordEncoder.matches(rawSecret, credential.getSecretHash())) {
            throw BusinessException.of(ErrorCode.INVALID_API_KEY, "Invalid API key secret");
        }

        // Step 5: load the owning service and ensure it is active
        ServiceEntity service = serviceRepository.findById(credential.getServiceId())
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        if (!"active".equals(service.getStatus())) {
            throw BusinessException.of(ErrorCode.SERVICE_NOT_AUTHORIZED, "Service is not active");
        }

        // Step 6: build the resolved principal
        return new CurrentServicePrincipal(service.getId(), service.getName(), service.getOwnerTeamId(), service.getEnvironmentId());
    }
}
