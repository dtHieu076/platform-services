package com.workflowplatform.core.identityaccess.user.domain.policy;

import com.workflowplatform.core.identityaccess.user.domain.valueobject.UserId;
import java.util.Objects;

public final class UserDisablePolicy {
    public void validate(UserId actorId, UserId targetUserId, boolean targetIsLastActiveAdmin, boolean ownsActiveProcessDefinition) {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(targetUserId, "targetUserId");
        if (actorId.equals(targetUserId)) throw new IllegalStateException("CANNOT_DISABLE_SELF");
        if (targetIsLastActiveAdmin) throw new IllegalStateException("CANNOT_DISABLE_LAST_ADMIN");
        if (ownsActiveProcessDefinition) throw new IllegalStateException("USER_OWNS_ACTIVE_PROCESS_DEFINITION");
    }
}
