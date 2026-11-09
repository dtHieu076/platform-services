package com.workflowplatform.core.identityaccess.authentication.dto;

import java.util.UUID;

public final class SsoContracts {

    private SsoContracts() {
    }

    public record ConfigureSsoRequest(
            String provider,
            String issuerUrl,
            String clientId,
            String clientSecret,
            String redirectUri,
            boolean enabled,
            boolean testSucceeded,
            boolean confirmed) {
    }

    public record DisableSsoRequest(String reason) {
    }

    public record TestSsoConnectionRequest(String issuerUrl) {
    }

    public record CompleteSsoCallbackRequest(String code, String state, String redirectUri) {
    }

    public record SsoAuthorizeRedirectResponse(String redirectUrl, String state) {
    }

    public record SsoCallbackResponse(String token, String redirectUrl, UUID userId, String email) {
    }

    public record SsoConfigurationResponse(
            boolean configured,
            boolean enabled,
            String provider,
            String issuerUrl,
            String clientIdMasked) {
    }

    public record SsoConnectionTestResponse(boolean success, String message, long latencyMs) {
    }
}