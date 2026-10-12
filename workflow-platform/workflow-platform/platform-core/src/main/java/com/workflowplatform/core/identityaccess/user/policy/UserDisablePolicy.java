package com.workflowplatform.core.identityaccess.user.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class UserDisablePolicy {

  public void validate(
      UUID actorId,
      UUID targetUserId,
      boolean targetIsLastActiveAdmin,
      boolean ownsActiveProcessDefinition) {
    Objects.requireNonNull(actorId, "actorId");
    Objects.requireNonNull(targetUserId, "targetUserId");
    if (actorId.equals(targetUserId)) {
      throw BusinessException.of(ErrorCode.CANNOT_DISABLE_SELF, "CANNOT_DISABLE_SELF");
    }
    if (targetIsLastActiveAdmin) {
      throw BusinessException.of(ErrorCode.CANNOT_REMOVE_LAST_ADMIN, "CANNOT_DISABLE_LAST_ADMIN");
    }
    if (ownsActiveProcessDefinition) {
      throw BusinessException.of(
          ErrorCode.OWNER_TEAM_ORPHAN_RISK, "USER_OWNS_ACTIVE_PROCESS_DEFINITION");
    }
  }
}
