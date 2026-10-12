package com.workflowplatform.core.identityaccess.authentication.integration;

import java.util.Set;
import java.util.UUID;

public interface AuthenticationAuthorizationPort {

  Set<String> rolesOf(UUID userId);

  Set<UUID> teamIdsOf(UUID userId);
}
