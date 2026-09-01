package com.workflowplatform.core.identityaccess.user.domain.policy;

import com.workflowplatform.core.identityaccess.user.domain.valueobject.TeamId;
import java.util.Objects;
import java.util.Set;

public final class UserTeamScopePolicy {
    public void validateReplaceScopes(Set<TeamId> requestedTeamIds, boolean allTeamsExist) {
        Objects.requireNonNull(requestedTeamIds, "requestedTeamIds");
        if (!allTeamsExist) throw new IllegalArgumentException("UNKNOWN_TEAM_SCOPE");
    }
}
