package com.workflowplatform.core.identityaccess.user.application.port.out;

import java.util.Set;
import java.util.UUID;

public interface CurrentUserPort {
    UUID currentUserId();
    Set<String> currentRoles();
}
