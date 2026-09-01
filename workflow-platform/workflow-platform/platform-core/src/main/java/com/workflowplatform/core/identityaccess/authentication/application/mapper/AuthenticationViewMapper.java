package com.workflowplatform.core.identityaccess.authentication.application.mapper;

import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationAccountView;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationView;
import java.util.Set;
import java.util.UUID;

public final class AuthenticationViewMapper {

    public AuthenticationView toAuthenticationView(
            AuthenticationAccountView account,
            String token,
            Set<String> roles,
            Set<UUID> teamIds) {
        return new AuthenticationView(
                token,
                account.id(),
                account.email(),
                account.displayName(),
                roles == null ? Set.of() : Set.copyOf(roles),
                teamIds == null ? Set.of() : Set.copyOf(teamIds),
                account.mustChangePassword());
    }
}