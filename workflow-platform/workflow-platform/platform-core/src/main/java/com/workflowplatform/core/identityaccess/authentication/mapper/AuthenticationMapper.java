package com.workflowplatform.core.identityaccess.authentication.mapper;

import com.workflowplatform.core.identityaccess.authentication.dto.response.AuthenticationSessionResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoAuthorizeRedirectResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoCallbackResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoConfigurationResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoConnectionTestResponse;
import com.workflowplatform.core.identityaccess.authentication.entity.SsoConfigurationEntity;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class AuthenticationMapper {

    private AuthenticationMapper() {
    }

    public static AuthenticationSessionResponse toSessionResponse(
                    String accessToken,
            Instant accessExpiresAt,
            String rawRefreshToken,
            Instant refreshExpiresAt,
            UUID userId,
            String email,
            String displayName,
            UUID organizationId,
                    String organizationName,
            UUID defaultEnvironmentId,
            String defaultEnvironmentName,
            Set<String> roles,
                    Set<UUID> teamIds,
            boolean mustChangePassword,
                    List<AuthenticationSessionResponse.AvailableOrganization> availableOrganizations) {
        return new AuthenticationSessionResponse(
                accessToken,
                accessExpiresAt,
                rawRefreshToken,
                refreshExpiresAt,
                userId,
                email,
                displayName,
                organizationId,
                        organizationName,
                defaultEnvironmentId,
                defaultEnvironmentName,
                roles == null ? Set.of() : roles,
                        teamIds == null ? Set.of() : teamIds,
                mustChangePassword,
                availableOrganizations);
    }

    public static SsoConfigurationResponse toConfigResponse(SsoConfigurationEntity entity) {
        if (entity == null) {
            return new SsoConfigurationResponse(false, false, "oidc", null, null);
        }
        return new SsoConfigurationResponse(
                true,
                entity.isEnabled(),
                entity.getProvider(),
                entity.getIssuerUrl(),
                mask(entity.getClientId()));
    }

    public static SsoAuthorizeRedirectResponse toAuthorizeResponse(String url, String state) {
        return new SsoAuthorizeRedirectResponse(url, state);
    }

    public static SsoCallbackResponse toCallbackResponse(
            String token, String redirectUrl, UUID userId, String email) {
        return new SsoCallbackResponse(token, redirectUrl, userId, email);
    }

    public static SsoConnectionTestResponse toConnectionTestResponse(
            boolean success, String message, long latencyMs) {
        return new SsoConnectionTestResponse(success, message, latencyMs);
    }

    private static String mask(String value) {
        if (value == null || value.length() < 4)
            return "****";
        return "****" + value.substring(value.length() - 4);
    }
}