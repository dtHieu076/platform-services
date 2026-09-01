package com.workflowplatform.core.identityaccess.user.application.port.out;

import java.util.Set;
import java.util.UUID;

/**
 * Outbound Port ghi nhận nhật ký kiểm toán bất biến cho Module User (BR-004 / BR-005).
 */
public interface UserAuditPort {

    void userCreated(UUID actorId, UUID userId, String email);

    void userProfileUpdated(UUID actorId, UUID userId, String displayName);

    void userDisabled(UUID actorId, UUID userId, String reason);

    void userRolesReplaced(UUID actorId, UUID userId, Set<String> beforeRoles, Set<String> afterRoles);

    void userTeamScopesReplaced(UUID actorId, UUID userId, Set<UUID> beforeTeamIds, Set<UUID> afterTeamIds);

    void userPasswordChanged(UUID userId, String ipAddress, String userAgent);

    void userPasswordReset(UUID actorId, UUID targetUserId, String reason, String ipAddress, String userAgent);
}
