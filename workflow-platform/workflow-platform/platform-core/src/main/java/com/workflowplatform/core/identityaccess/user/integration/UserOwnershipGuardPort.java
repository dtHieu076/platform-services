package com.workflowplatform.core.identityaccess.user.integration;

import java.util.UUID;

public interface UserOwnershipGuardPort {
  boolean ownsActiveProcessDefinition(UUID userId);
}
