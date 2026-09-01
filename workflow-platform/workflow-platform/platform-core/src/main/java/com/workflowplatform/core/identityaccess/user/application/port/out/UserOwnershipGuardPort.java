package com.workflowplatform.core.identityaccess.user.application.port.out;

import java.util.UUID;

public interface UserOwnershipGuardPort {
    boolean ownsActiveProcessDefinition(UUID userId);
}
