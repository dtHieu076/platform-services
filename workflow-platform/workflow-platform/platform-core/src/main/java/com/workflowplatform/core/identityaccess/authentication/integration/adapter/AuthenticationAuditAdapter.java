package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.identityaccess.authentication.integration.port.AuthenticationAuditPort;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class AuthenticationAuditAdapter implements AuthenticationAuditPort {

    private final AuditLogWriter auditLogWriter;

    public AuthenticationAuditAdapter(AuditLogWriter auditLogWriter) {
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
    }

    @Override
    public void loginSucceeded(UUID userId, String email, String ipAddress, String userAgent) {
        auditLogWriter.write(
                AppendAuditLogRequest.forUserAction(
                        userId,
                        "auth.login_success",
                        "user",
                        userId.toString(),
                        email,
                        null,
                        Map.of("email", safe(email), "status", "active"),
                        "User logged in successfully via Local Authentication",
                        ipAddress,
                        userAgent));
    }

    @Override
    public void loginFailed(String email, String ipAddress, String userAgent) {
        auditLogWriter.write(
                AppendAuditLogRequest.forSystemAction(
                        "auth.login_failure",
                        "auth",
                        identifier(email),
                        email,
                        Map.of("email", safe(email), "status", "failed"),
                        "Failed local login attempt detected",
                        ipAddress,
                        userAgent));
    }

    @Override
    public void loginBlocked(String email, String ipAddress, String userAgent) {
        auditLogWriter.write(
                AppendAuditLogRequest.forSystemAction(
                        "auth.login_blocked",
                        "auth",
                        identifier(email),
                        email,
                        Map.of("email", safe(email), "status", "blocked_15_mins"),
                        "Account temporarily locked due to 5 consecutive failed login attempts",
                        ipAddress,
                        userAgent));
    }

    @Override
    public void loginRejected(String email, String reasonCode, String ipAddress, String userAgent) {
        String safeReasonCode = reasonCode == null || reasonCode.isBlank() ? "UNKNOWN" : reasonCode.trim();
        auditLogWriter.write(
                AppendAuditLogRequest.forSystemAction(
                        "auth.login_rejected",
                        "auth",
                        identifier(email),
                        email,
                        Map.of("email", safe(email), "status", "rejected", "reason", safeReasonCode),
                        "Local login request rejected",
                        ipAddress,
                        userAgent));
    }

    @Override
    public void logout(UUID userId) {
        if (userId == null) {
            return;
        }
        auditLogWriter.write(
                AppendAuditLogRequest.forUserSimple(
                        userId,
                        "auth.logout",
                        "user",
                        userId.toString(),
                        userId.toString(),
                        "User logged out session",
                        null,
                        null));
    }

    @Override
    public void tokenRefreshed(UUID userId) {
        if (userId == null) {
            return;
        }
        auditLogWriter.write(
                AppendAuditLogRequest.forUserSimple(
                        userId,
                        "auth.token_refresh",
                        "user",
                        userId.toString(),
                        userId.toString(),
                        "User refreshed JWT session",
                        null,
                        null));
    }

    @Override
    public void ssoConfigured(UUID actorId, String provider, String issuerUrl) {
        auditLogWriter.write(
                AppendAuditLogRequest.forUserAction(
                        actorId,
                        "config.update",
                        "sso_config",
                        identifier(provider),
                        provider,
                        null,
                        Map.of("provider", safe(provider), "issuerUrl", safe(issuerUrl)),
                        "SSO configuration updated",
                        null,
                        null));
    }

    @Override
    public void ssoDisabled(UUID actorId, String reason) {
        auditLogWriter.write(
                AppendAuditLogRequest.forUserAction(
                        actorId,
                        "config.update",
                        "sso_config",
                        "oidc",
                        "oidc",
                        Map.of("enabled", true),
                        Map.of("enabled", false),
                        reason,
                        null,
                        null));
    }

    @Override
    public void ssoConnectionTested(String issuerUrl, boolean success) {
        // Chỉ log application log — không cần audit trail dài hạn.
    }

    @Override
    public void ssoCallbackCompleted(UUID userId, String email) {
        // Chỉ log application log — không cần audit trail dài hạn.
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String identifier(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }
}