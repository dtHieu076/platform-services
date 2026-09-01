package com.workflowplatform.core.identityaccess.user.application.mapper;

import com.workflowplatform.core.identityaccess.user.application.view.*;
import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;
import java.util.*;

public final class UserViewMapper {
    public UserView toView(UserAccount user, Set<String> roles, Set<UUID> teamIds) {
        return new UserView(user.id().value(), user.email().value(), user.displayName().value(), roles, teamIds, user.isDisabled(), user.createdAt(), user.updatedAt(), user.lastLoginAt());
    }
    public UserDetailView toDetail(UserAccount user, Set<String> roles, Set<UUID> teamIds, Map<UUID,String> teamNames) {
        return new UserDetailView(user.id().value(), user.email().value(), user.displayName().value(), roles, teamIds, teamNames, user.isDisabled(), user.createdAt(), user.updatedAt(), user.lastLoginAt());
    }
}
