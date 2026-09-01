package com.workflowplatform.core.identityaccess.user.application.mapper;

import com.workflowplatform.core.identityaccess.user.application.view.UserProfileView;
import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;
import java.util.Set;
import java.util.UUID;

public final class UserProfileViewMapper {
    public UserProfileView toProfile(UserAccount user, Set<String> roles, Set<UUID> teamIds) {
        return new UserProfileView(user.id().value(), user.email().value(), user.displayName().value(), roles, teamIds, user.lastLoginAt());
    }
}
