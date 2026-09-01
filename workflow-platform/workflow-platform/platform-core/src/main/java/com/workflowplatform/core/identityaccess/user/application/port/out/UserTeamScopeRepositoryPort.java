package com.workflowplatform.core.identityaccess.user.application.port.out;

import java.util.Set;
import java.util.UUID;

public interface UserTeamScopeRepositoryPort {
    Set<UUID> findTeamIdsByUserId(UUID userId);
    void replaceTeamScopes(UUID userId, Set<UUID> teamIds);
}
