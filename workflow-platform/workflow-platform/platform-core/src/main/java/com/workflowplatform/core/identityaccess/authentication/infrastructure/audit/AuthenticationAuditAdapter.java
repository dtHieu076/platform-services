package com.workflowplatform.core.identityaccess.authentication.infrastructure.audit;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuditPort;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adapter triển khai AuthenticationAuditPort:
 * 1. Ghi log có cấu trúc qua SLF4J (Tầng 1 - Application Log)
 * 2. Ghi trực tiếp bản ghi kiểm toán Bất biến vào bảng CSDL audit_logs qua AuditLogWriter.write(...)
 */
public final class AuthenticationAuditAdapter implements AuthenticationAuditPort {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationAuditAdapter.class);

    private final AuditLogWriter auditLogWriter;

    public AuthenticationAuditAdapter(AuditLogWriter auditLogWriter) {
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
    }

    @Override
    public void loginSucceeded(UUID userId, String email, String ipAddress, String userAgent) {
        log.info("audit_action=auth.login_success userId={} email={} ip={} userAgent={}", userId, email, ipAddress, userAgent);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                userId,
                "auth.login_success",
                "user",
                userId.toString(),
                email,
                null,
                Map.of("email", email, "status", "active"),
                "User logged in successfully via Local Authentication",
                ipAddress,
                userAgent
        ));
    }

    @Override
    public void loginFailed(String email, String ipAddress, String userAgent) {
        log.warn("audit_action=auth.login_failure email={} ip={} userAgent={}", email, ipAddress, userAgent);

        auditLogWriter.write(AppendAuditLogCommand.forSystemAction(
                "auth.login_failure",
                "auth",
                email == null ? "unknown" : email,
                email,
                Map.of("email", email == null ? "" : email, "status", "failed"),
                "Failed local login attempt detected",
                ipAddress,
                userAgent
        ));
    }

    @Override
    public void loginBlocked(String email, String ipAddress, String userAgent) {
        log.warn("audit_action=auth.login_blocked email={} ip={} userAgent={}", email, ipAddress, userAgent);

        auditLogWriter.write(AppendAuditLogCommand.forSystemAction(
                "auth.login_blocked",
                "auth",
                email == null ? "unknown" : email,
                email,
                Map.of("email", email == null ? "" : email, "status", "blocked_15_mins"),
                "Account temporarily locked due to 5 consecutive failed login attempts",
                ipAddress,
                userAgent
        ));
    }

    @Override
    public void logout(UUID userId) {
        log.info("audit_action=auth.logout userId={}", userId);

        if (userId != null) {
            auditLogWriter.write(AppendAuditLogCommand.forUserSimple(
                    userId,
                    "auth.logout",
                    "user",
                    userId.toString(),
                    userId.toString(),
                    "User logged out session",
                    null,
                    null
            ));
        }
    }

    @Override
    public void tokenRefreshed(UUID userId) {
        log.info("audit_action=auth.token_refresh userId={}", userId);

        if (userId != null) {
            auditLogWriter.write(AppendAuditLogCommand.forUserSimple(
                    userId,
                    "auth.token_refresh",
                    "user",
                    userId.toString(),
                    userId.toString(),
                    "User refreshed JWT session",
                    null,
                    null
            ));
        }
    }

    @Override
    public void ssoConfigured(UUID actorId, String provider, String issuerUrl) {
        log.info("audit_action=config.update actorId={} provider={} issuerUrl={}", actorId, provider, issuerUrl);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "config.update",
                "sso_config",
                provider,
                provider,
                null,
                Map.of("provider", provider, "issuerUrl", issuerUrl),
                "SSO configuration updated",
                null,
                null
        ));
    }

    @Override
    public void ssoDisabled(UUID actorId, String reason) {
        log.info("audit_action=config.update actorId={} reason={}", actorId, reason);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "config.update",
                "sso_config",
                "oidc",
                "oidc",
                Map.of("enabled", true),
                Map.of("enabled", false),
                reason,
                null,
                null
        ));
    }

    @Override
    public void ssoConnectionTested(String issuerUrl, boolean success) {
        log.debug("audit_action=sso.test_connection issuerUrl={} success={}", issuerUrl, success);
    }

    @Override
    public void ssoCallbackCompleted(UUID userId, String email) {
        log.info("audit_action=auth.sso_login_success userId={} email={}", userId, email);

        if (userId != null) {
            auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                    userId,
                    "auth.sso_login_success",
                    "user",
                    userId.toString(),
                    email,
                    null,
                    Map.of("email", email, "provider", "sso"),
                    "User authenticated via SSO",
                    null,
                    null
            ));
        }
    }
}