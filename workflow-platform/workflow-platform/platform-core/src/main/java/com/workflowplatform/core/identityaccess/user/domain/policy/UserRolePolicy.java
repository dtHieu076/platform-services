package com.workflowplatform.core.identityaccess.user.domain.policy;

import com.workflowplatform.core.identityaccess.user.domain.valueobject.RoleName;
import com.workflowplatform.core.identityaccess.user.domain.valueobject.UserId;
import java.util.Objects;
import java.util.Set;

public final class UserRolePolicy {
    private static final RoleName PLATFORM_ADMIN = RoleName.of("platform_admin");
    public void validateReplaceRoles(UserId actorId, UserId targetUserId, Set<RoleName> beforeRoles, Set<RoleName> afterRoles, boolean targetIsLastActiveAdmin) {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(targetUserId, "targetUserId");
        Objects.requireNonNull(beforeRoles, "beforeRoles");
        Objects.requireNonNull(afterRoles, "afterRoles");
        if (afterRoles.isEmpty()) throw new IllegalArgumentException("At least one role is required");
        boolean removedPlatformAdmin = beforeRoles.contains(PLATFORM_ADMIN) && !afterRoles.contains(PLATFORM_ADMIN);
        if (actorId.equals(targetUserId) && removedPlatformAdmin) throw new IllegalStateException("CANNOT_REVOKE_OWN_ADMIN_ROLE");
        if (removedPlatformAdmin && targetIsLastActiveAdmin) throw new IllegalStateException("CANNOT_REMOVE_LAST_ADMIN");
    }
}
