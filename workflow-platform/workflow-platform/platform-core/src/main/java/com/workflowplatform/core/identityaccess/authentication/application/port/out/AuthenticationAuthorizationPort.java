package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import java.util.Set;
import java.util.UUID;

public interface AuthenticationAuthorizationPort {
    Set<String> rolesOf(UUID userId);

    Set<UUID> teamIdsOf(UUID userId);
}
