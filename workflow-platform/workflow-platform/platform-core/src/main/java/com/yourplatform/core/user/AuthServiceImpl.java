package com.yourplatform.core.user;

import com.yourplatform.core.common.audit.AuditLogWriter;
import com.yourplatform.core.infrastructure.http.HttpProbeService;
import com.yourplatform.core.user.dto.SsoConfigRequest;
import com.yourplatform.core.user.dto.SsoTestConnectionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Map;

/**
 * Implements UC-52 (SSO configuration). Local-account authentication
 * (handled by JwtAuthenticationFilter and password login, outside this
 * scaffold's controller surface) always remains available as a fallback
 * per the use case's exception flow.
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SystemConfigStore systemConfigStore;
    private final HttpProbeService httpProbeService;
    private final AuditLogWriter auditLogWriter;

    @Override
    @Transactional
    public Map<String, Object> configureSso(SsoConfigRequest request) {
        // Step 1: persist the SSO configuration via the shared system config store
        systemConfigStore.saveGroup("security", Map.of(
                "sso.issuer_url", request.getIssuerUrl(), "sso.client_id", request.getClientId(),
                "sso.client_secret", request.getClientSecret(), "sso.enabled", String.valueOf(true)));

        // Step 2: audit log — the SSO client secret is masked at storage level
        // (is_secret=true handled by the store)
        auditLogWriter.write(null, "config.update", "sso_config", "sso", "sso", null,
                Map.of("issuerUrl", request.getIssuerUrl(), "clientId", request.getClientId()), null);

        return Map.of("configured", true, "issuerUrl", request.getIssuerUrl());
    }

    @Override
    public SsoTestConnectionResponse testSsoConnection(SsoConfigRequest request) {
        // Step 1: Probe the issuer's well-known OIDC discovery endpoint
        String discoveryUrl = request.getIssuerUrl().replaceAll("/+$", "") + "/.well-known/openid-configuration";
        HttpProbeService.ProbeResult result = httpProbeService.get(discoveryUrl, Duration.ofSeconds(5));

        // Step 2: Compile a human-readable diagnostic message directly from the probe
        // outcome
        String message = result.success()
                ? "SSO connection test succeeded. Latency: " + result.latencyMs() + "ms"
                : "SSO connection test failed. Error: " + result.errorMessage();

        // Step 3: Build the response reports reachability
        SsoTestConnectionResponse response = new SsoTestConnectionResponse();
        response.setSuccess(result.success());
        response.setMessage(message);
        return response;
    }
}
