package com.workflowplatform.core.identityaccess.user.integration.adapter;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.identityaccess.user.integration.UserAuditPort;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class UserAuditAdapter implements UserAuditPort {

  private final AuditLogWriter auditLogWriter;

  public UserAuditAdapter(AuditLogWriter auditLogWriter) {
    this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
  }

  @Override
  public void userCreated(UUID actorId, UUID userId, String email) {
    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
            actorId,
            "user.create",
            "user",
            userId.toString(),
            email,
            null,
            Map.of("email", email, "status", "active"),
            "User account created",
            null,
            null));
  }

  @Override
  public void userProfileUpdated(UUID actorId, UUID userId, String displayName) {
    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
            actorId,
            "user.update",
            "user",
            userId.toString(),
            displayName,
            null,
            Map.of("displayName", displayName),
            "User profile updated",
            null,
            null));
  }

  @Override
  public void userDisabled(UUID actorId, UUID userId, String reason) {
    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
            actorId,
            "user.disable",
            "user",
            userId.toString(),
            userId.toString(),
            Map.of("status", "active"),
            Map.of("status", "disabled"),
            reason,
            null,
            null));
  }

  @Override
  public void userRolesReplaced(
      UUID actorId, UUID userId, Set<String> beforeRoles, Set<String> afterRoles) {
    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
            actorId,
            "user.role_grant",
            "user",
            userId.toString(),
            userId.toString(),
            Map.of("roles", beforeRoles == null ? Set.of() : beforeRoles),
            Map.of("roles", afterRoles == null ? Set.of() : afterRoles),
            "User roles replaced",
            null,
            null));
  }

  @Override
  public void userTeamScopesReplaced(
      UUID actorId, UUID userId, Set<UUID> beforeTeamIds, Set<UUID> afterTeamIds) {
    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
            actorId,
            "user.scope_grant",
            "user",
            userId.toString(),
            userId.toString(),
            Map.of("teamIds", beforeTeamIds == null ? Set.of() : beforeTeamIds),
            Map.of("teamIds", afterTeamIds == null ? Set.of() : afterTeamIds),
            "User team scopes replaced",
            null,
            null));
  }

  @Override
  public void userPasswordChanged(UUID userId, String ipAddress, String userAgent) {
    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
            userId,
            "user.password_change_self",
            "user",
            userId.toString(),
            userId.toString(),
            null,
            Map.of("action", "self_password_change_success"),
            "User changed password via self-service",
            ipAddress,
            userAgent));
  }

  @Override
  public void userPasswordReset(
      UUID actorId, UUID targetUserId, String reason, String ipAddress, String userAgent) {
    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
            actorId,
            "user.password_reset",
            "user",
            targetUserId.toString(),
            targetUserId.toString(),
            null,
            Map.of("action", "admin_password_reset_success"),
            reason,
            ipAddress,
            userAgent));
  }
}
