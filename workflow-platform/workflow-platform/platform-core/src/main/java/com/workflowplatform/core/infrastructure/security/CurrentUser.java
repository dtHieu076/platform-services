package com.workflowplatform.core.infrastructure.security;

import com.workflowplatform.core.common.scope.ScopedPrincipal;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;
import java.util.UUID;

/**
 * Authenticated AdminUI user (Bearer JWT), attached to the Spring Security
 * context as the Authentication principal by {@link JwtAuthenticationFilter}.
 */
@Getter
@AllArgsConstructor
public class CurrentUser implements ScopedPrincipal {

    private final UUID id;
    private final String email;
    private final Set<String> roles;
    private final Set<UUID> teamIds;

    @Override
    public boolean isPlatformAdmin() {
        return roles.contains("platform_admin");
    }

    @Override
    public Set<UUID> getTeamIds() {
        return teamIds;
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}
