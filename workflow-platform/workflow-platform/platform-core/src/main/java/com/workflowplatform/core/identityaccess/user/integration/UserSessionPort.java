package com.workflowplatform.core.identityaccess.user.integration;

import java.util.UUID;

public interface UserSessionPort {

  void invalidateAllSessions(UUID userId);
}
