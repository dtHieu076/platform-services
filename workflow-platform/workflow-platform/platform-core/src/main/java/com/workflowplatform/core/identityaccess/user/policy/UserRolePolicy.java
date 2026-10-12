package com.workflowplatform.core.identityaccess.user.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class UserRolePolicy {

  private static final String PLATFORM_ADMIN = "platform_admin";

  public void validateReplaceRoles(
      UUID actorId,
      UUID targetUserId,
      Set<String> beforeRoles,
      Set<String> afterRoles,
      boolean targetIsLastActiveAdmin) {

    Objects.requireNonNull(actorId, "actorId");
    Objects.requireNonNull(targetUserId, "targetUserId");
    Objects.requireNonNull(beforeRoles, "beforeRoles");
    Objects.requireNonNull(afterRoles, "afterRoles");

    if (afterRoles.isEmpty()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Phải có ít nhất 1 vai trò");
    }
    boolean removedPlatformAdmin =
        beforeRoles.contains(PLATFORM_ADMIN) && !afterRoles.contains(PLATFORM_ADMIN);
    if (actorId.equals(targetUserId) && removedPlatformAdmin) {
      throw BusinessException.of(
          ErrorCode.CANNOT_REVOKE_OWN_ADMIN_ROLE, "CANNOT_REVOKE_OWN_ADMIN_ROLE");
    }
    if (removedPlatformAdmin && targetIsLastActiveAdmin) {
      throw BusinessException.of(ErrorCode.CANNOT_REMOVE_LAST_ADMIN, "CANNOT_REMOVE_LAST_ADMIN");
    }
  }
}
