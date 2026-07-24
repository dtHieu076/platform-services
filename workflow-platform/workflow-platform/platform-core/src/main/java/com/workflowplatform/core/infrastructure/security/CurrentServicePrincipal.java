package com.workflowplatform.core.infrastructure.security;

import com.workflowplatform.core.common.scope.ScopedPrincipal;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;
import java.util.UUID;

/**
 * Authenticated satellite service (X-Api-Key), attached to the Spring
 * Security context as the Authentication principal by {@link ApiKeyAuthenticationFilter}.
 * Services never bypass team scope for read access outside their own resources,
 * but they are also never "platform admin" — isPlatformAdmin always returns false.
 */
@Getter
@AllArgsConstructor
public class CurrentServicePrincipal implements ScopedPrincipal {

    private final UUID id;
    private final String serviceName;
    private final UUID ownerTeamId;
    private final UUID environmentId;

    @Override
    public boolean isPlatformAdmin() {
        return false;
    }

    @Override
    public Set<UUID> getTeamIds() {
        return ownerTeamId == null ? Set.of() : Set.of(ownerTeamId);
    }
}
