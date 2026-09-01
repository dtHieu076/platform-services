package com.workflowplatform.core.identityaccess.user.infrastructure.audit;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAuditPort;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adapter triển khai UserAuditPort kết nối trực tiếp với AuditLogWriter (Tầng Bất biến - BR-004 / BR-005).
 */
public final class UserAuditAdapter implements UserAuditPort {

    private static final Logger log = LoggerFactory.getLogger(UserAuditAdapter.class);

    private final AuditLogWriter auditLogWriter;

    public UserAuditAdapter(AuditLogWriter auditLogWriter) {
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
    }

    @Override
    public void userCreated(UUID actorId, UUID userId, String email) {
        log.info("audit_action=user.create actorId={} targetUserId={} email={}", actorId, userId, email);
        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "user.create",
                "user",
                userId.toString(),
                email,
                null,
                Map.of("email", email, "status", "active"),
                "User account created",
                null,
                null
        ));
    }

    @Override
    public void userProfileUpdated(UUID actorId, UUID userId, String displayName) {
        log.info("audit_action=user.update actorId={} targetUserId={} displayName={}", actorId, userId, displayName);
        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "user.update",
                "user",
                userId.toString(),
                displayName,
                null,
                Map.of("displayName", displayName),
                "User profile updated",
                null,
                null
        ));
    }

    @Override
    public void userDisabled(UUID actorId, UUID userId, String reason) {
        log.info("audit_action=user.disable actorId={} targetUserId={} reason={}", actorId, userId, reason);
        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "user.disable",
                "user",
                userId.toString(),
                userId.toString(),
                Map.of("status", "active"),
                Map.of("status", "disabled"),
                reason,
                null,
                null
        ));
    }

    @Override
    public void userRolesReplaced(UUID actorId, UUID userId, Set<String> beforeRoles, Set<String> afterRoles) {
        log.info("audit_action=user.role_grant actorId={} targetUserId={} before={} after={}", actorId, userId, beforeRoles, afterRoles);
        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "user.role_grant",
                "user",
                userId.toString(),
                userId.toString(),
                Map.of("roles", beforeRoles == null ? Set.of() : beforeRoles),
                Map.of("roles", afterRoles == null ? Set.of() : afterRoles),
                "User roles replaced",
                null,
                null
        ));
    }

    @Override
    public void userTeamScopesReplaced(UUID actorId, UUID userId, Set<UUID> beforeTeamIds, Set<UUID> afterTeamIds) {
        log.info("audit_action=user.scope_grant actorId={} targetUserId={} before={} after={}", actorId, userId, beforeTeamIds, afterTeamIds);
        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "user.scope_grant",
                "user",
                userId.toString(),
                userId.toString(),
                Map.of("teamIds", beforeTeamIds == null ? Set.of() : beforeTeamIds),
                Map.of("teamIds", afterTeamIds == null ? Set.of() : afterTeamIds),
                "User team scopes replaced",
                null,
                null
        ));
    }

    @Override
    public void userPasswordChanged(UUID userId, String ipAddress, String userAgent) {
        log.info("audit_action=user.password_change_self userId={} ip={}", userId, ipAddress);
        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                userId,
                "user.password_change_self",
                "user",
                userId.toString(),
                userId.toString(),
                null,
                Map.of("action", "self_password_change_success"),
                "User changed password via self-service",
                ipAddress,
                userAgent
        ));
    }

    @Override
    public void userPasswordReset(UUID actorId, UUID targetUserId, String reason, String ipAddress, String userAgent) {
        log.info("audit_action=user.password_reset actorId={} targetUserId={} reason={}", actorId, targetUserId, reason);
        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "user.password_reset",
                "user",
                targetUserId.toString(),
                targetUserId.toString(),
                null,
                Map.of("action", "admin_password_reset_success"),
                reason,
                ipAddress,
                userAgent
        ));
    }
}
