package com.workflowplatform.core.identityaccess.user.domain.policy;

import com.workflowplatform.core.identityaccess.user.domain.valueobject.RoleName;
import java.util.Objects;
import java.util.Set;

public final class UserCreationPolicy {
    public void validate(boolean emailAlreadyExists, Set<RoleName> requestedRoles) {
        if (emailAlreadyExists) throw new IllegalStateException("EMAIL_ALREADY_EXISTS");
        Objects.requireNonNull(requestedRoles, "requestedRoles");
        if (requestedRoles.isEmpty()) throw new IllegalArgumentException("At least one role is required");
    }
}
